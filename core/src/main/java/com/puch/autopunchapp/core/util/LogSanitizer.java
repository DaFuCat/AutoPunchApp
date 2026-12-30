package com.puch.autopunchapp.core.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 在日志写入内存和文件前，统一遮盖 Cookie、Token、密码等凭据值。
 */
public final class LogSanitizer {

    private static final Pattern SENSITIVE_HEADER = Pattern.compile(
            "(?i)(\\b(?:cookie|set-cookie|authorization|x-auth-token)\\s*:\\s*)([^\\r\\n]+)");

    private static final Pattern SENSITIVE_PAIR = Pattern.compile(
            "(?i)(\"?(?:[a-z0-9_-]*(?:password|passwd|pwd|cookie|authorization|secret_key|api_key|"
                    + "secret|token|apikey|pkey|sessionid)|session)\"?\\s*[:=]\\s*)"
                    + "(\"(?:\\\\.|[^\"\\\\])*\"|[^\\s,;&}\\r\\n]+)");

    private LogSanitizer() {
    }

    public static String sanitize(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        String sanitized = replaceValues(SENSITIVE_HEADER, message, true);
        return replaceValues(SENSITIVE_PAIR, sanitized, false);
    }

    private static String replaceValues(Pattern pattern, String input, boolean headerValue) {
        Matcher matcher = pattern.matcher(input);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            String replacement = matcher.group(1) + "***";
            if (!headerValue && matcher.group(2).startsWith("\"")) {
                replacement = matcher.group(1) + "\"***\"";
            }
            matcher.appendReplacement(output, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(output);
        return output.toString();
    }
}
