package com.puch.autopunchapp.core.network;

import java.util.List;

/**
 * 根据当前版本与更新通道，从云端发行版中选出最合适的新版本。
 */
public final class ReleaseSelector {

    private ReleaseSelector() {
    }

    /**
     * @param candidates         云端可用的发行版
     * @param currentVersion     当前安装包的 versionName
     * @param includePrereleases 是否接收 alpha/beta/rc 等预览版本
     * @return 比当前版本更新的最高版本；没有可用更新时返回 null
     */
    public static UpdateInfo selectBest(List<UpdateInfo> candidates, String currentVersion,
                                        boolean includePrereleases) {
        UpdateVersion current = UpdateVersion.parseVersion(currentVersion);
        if (current == null || candidates == null) {
            return null;
        }

        UpdateInfo best = null;
        UpdateVersion bestVersion = null;
        for (UpdateInfo candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            UpdateVersion version = UpdateVersion.parseVersion(candidate.getVersionName());
            if (version == null || (!includePrereleases && version.isPrerelease())) {
                continue;
            }
            if (version.compareTo(current) <= 0) {
                continue;
            }
            if (bestVersion == null || version.compareTo(bestVersion) > 0) {
                best = candidate;
                bestVersion = version;
            }
        }
        return best;
    }
}
