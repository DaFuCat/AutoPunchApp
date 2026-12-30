package com.puch.autopunchapp.core.network;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 应用更新使用的语义化版本。
 *
 * <p>支持 {@code 0.8.0-alpha.2}、{@code v0.7-alpha}、{@code AutoPunch-v0.4.1-release}
 * 等历史标签格式。历史标签中的 {@code -release} 视为正式版后缀。</p>
 */
public final class UpdateVersion implements Comparable<UpdateVersion> {

    private final List<Integer> core;
    private final List<String> prerelease;

    private UpdateVersion(List<Integer> core, List<String> prerelease) {
        this.core = Collections.unmodifiableList(core);
        this.prerelease = Collections.unmodifiableList(prerelease);
    }

    /**
     * 解析版本字符串。无法识别时返回 null，由调用方跳过该条目。
     */
    public static UpdateVersion parseVersion(String version) {
        if (version == null) {
            return null;
        }
        String value = version.trim();
        if (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        int buildMetadata = value.indexOf('+');
        if (buildMetadata >= 0) {
            value = value.substring(0, buildMetadata);
        }
        if (value.isEmpty()) {
            return null;
        }

        int dash = value.indexOf('-');
        String corePart = dash >= 0 ? value.substring(0, dash) : value;
        String prereleasePart = dash >= 0 ? value.substring(dash + 1) : "";
        if (dash >= 0 && prereleasePart.isEmpty()) {
            return null;
        }
        // 历史正式版标签使用 -release，而不是语义化版本的预发布标识。
        if ("release".equalsIgnoreCase(prereleasePart)) {
            prereleasePart = "";
        }

        List<Integer> core = new ArrayList<>();
        for (String token : corePart.split("\\.", -1)) {
            if (token.isEmpty()) {
                return null;
            }
            for (int i = 0; i < token.length(); i++) {
                if (!Character.isDigit(token.charAt(i))) {
                    return null;
                }
            }
            try {
                core.add(Integer.parseInt(token));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (core.isEmpty()) {
            return null;
        }

        List<String> prerelease = new ArrayList<>();
        if (!prereleasePart.isEmpty()) {
            for (String identifier : prereleasePart.split("\\.", -1)) {
                if (!isValidIdentifier(identifier)) {
                    return null;
                }
                prerelease.add(identifier);
            }
        }
        return new UpdateVersion(core, prerelease);
    }

    /**
     * 从 Gitee 标签中提取版本，兼容带产品名前缀的历史标签。
     */
    public static UpdateVersion parseTag(String tagName) {
        if (tagName == null) {
            return null;
        }
        String value = tagName.trim();
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                return parseVersion(value.substring(i));
            }
        }
        return null;
    }

    public boolean isPrerelease() {
        return !prerelease.isEmpty();
    }

    private static boolean isValidIdentifier(String identifier) {
        if (identifier.isEmpty()) {
            return false;
        }
        for (int i = 0; i < identifier.length(); i++) {
            char ch = identifier.charAt(i);
            boolean allowed = (ch >= '0' && ch <= '9')
                    || (ch >= 'a' && ch <= 'z')
                    || (ch >= 'A' && ch <= 'Z')
                    || ch == '-';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int compareTo(UpdateVersion other) {
        int coreLength = Math.max(core.size(), other.core.size());
        for (int i = 0; i < coreLength; i++) {
            int left = i < core.size() ? core.get(i) : 0;
            int right = i < other.core.size() ? other.core.get(i) : 0;
            int compared = Integer.compare(left, right);
            if (compared != 0) {
                return compared;
            }
        }

        if (prerelease.isEmpty() && other.prerelease.isEmpty()) {
            return 0;
        }
        if (prerelease.isEmpty()) {
            return 1;
        }
        if (other.prerelease.isEmpty()) {
            return -1;
        }

        int identifiers = Math.min(prerelease.size(), other.prerelease.size());
        for (int i = 0; i < identifiers; i++) {
            int compared = compareIdentifier(prerelease.get(i), other.prerelease.get(i));
            if (compared != 0) {
                return compared;
            }
        }
        return Integer.compare(prerelease.size(), other.prerelease.size());
    }

    private static int compareIdentifier(String left, String right) {
        boolean leftNumeric = isNumeric(left);
        boolean rightNumeric = isNumeric(right);
        if (leftNumeric && rightNumeric) {
            return new BigInteger(left).compareTo(new BigInteger(right));
        }
        if (leftNumeric) {
            return -1;
        }
        if (rightNumeric) {
            return 1;
        }
        return left.compareTo(right);
    }

    private static boolean isNumeric(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        int coreLength = Math.max(3, core.size());
        for (int i = 0; i < coreLength; i++) {
            if (i > 0) {
                builder.append('.');
            }
            builder.append(i < core.size() ? core.get(i) : 0);
        }
        if (!prerelease.isEmpty()) {
            builder.append('-').append(String.join(".", prerelease));
        }
        return builder.toString();
    }
}
