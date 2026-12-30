package com.puch.autopunchapp.core.network;

/**
 * 应用更新信息数据模型
 * 对应 Gitee Release API 返回的关键字段
 */
public class UpdateInfo {

    private final String versionName;
    private final String changelog;
    private final String downloadUrl;
    private final String fileName;

    public UpdateInfo(String versionName, String changelog, String downloadUrl, String fileName) {
        this.versionName = versionName;
        this.changelog = changelog;
        this.downloadUrl = downloadUrl;
        this.fileName = fileName;
    }

    public String getVersionName() {
        return versionName;
    }

    public String getChangelog() {
        return changelog;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public String getFileName() {
        return fileName;
    }

    /**
     * 判断当前版本是否需要更新
     *
     * @param currentVersion 当前版本号，如 "0.4"
     * @return 远程版本大于当前版本时返回 true
     */
    public boolean isNewerThan(String currentVersion) {
        UpdateVersion remote = UpdateVersion.parseVersion(versionName);
        UpdateVersion current = UpdateVersion.parseVersion(currentVersion);
        return remote != null && current != null && remote.compareTo(current) > 0;
    }
}
