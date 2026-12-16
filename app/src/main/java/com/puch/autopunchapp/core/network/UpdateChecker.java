package com.puch.autopunchapp.core.network;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.util.AppLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 应用更新检查器
 * 通过 Gitee Release API 获取最新版本信息
 */
public class UpdateChecker {

    private static final String TAG = "UpdateChecker";

    private final OkHttpClient httpClient;

    public UpdateChecker() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    /**
     * 从 Gitee tag_name 中提取纯版本号
     * 支持格式如 AutoPunch-v0.4.1-release、v0.5、0.3 等
     *
     * @param tagName Release 的 tag_name
     * @return 提取后的版本号，如 0.4.1
     */
    private static String extractVersionFromTag(String tagName) {
        if (tagName == null || tagName.isEmpty()) {
            return "";
        }
        Pattern pattern = Pattern.compile("(\\d+(?:\\.\\d+)*)");
        Matcher matcher = pattern.matcher(tagName);
        if (matcher.find()) {
            return matcher.group(1);
        }
        if (tagName.startsWith("v")) {
            return tagName.substring(1);
        }
        return tagName;
    }

    /**
     * 同步检查是否有新版本
     * 建议在后台线程中调用
     *
     * @param currentVersion 当前版本号
     * @return 有更新时返回 UpdateInfo，无更新或出错返回 null
     */
    public UpdateInfo checkForUpdate(String currentVersion) {
        try {
            Request request = new Request.Builder()
                    .url(AppConfig.UPDATE_API_URL)
                    .header("User-Agent", AppConfig.USER_AGENT)
                    .get()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    AppLogger.log(TAG + ": 检查更新失败，HTTP状态码: " + response.code());
                    return null;
                }

                String body = response.body() != null ? response.body().string() : "";
                if (body.isEmpty()) {
                    return null;
                }

                JSONObject release = new JSONObject(body);
                String tagName = release.optString("tag_name", "");
                if (tagName.isEmpty()) {
                    return null;
                }

                String remoteVersion = extractVersionFromTag(tagName);
                String changelog = release.optString("body", "暂无更新说明");

                JSONArray assets = release.optJSONArray("assets");
                if (assets == null || assets.length() == 0) {
                    AppLogger.log(TAG + ": Release 中未找到附件");
                    return null;
                }

                String fileName = null;
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    String name = asset.optString("name", "");
                    if (name.endsWith(".apk")) {
                        fileName = name;
                        break;
                    }
                }

                // 构造直接下载链接，避免 browser_download_url 的页面跳转
                String downloadUrl = fileName != null
                        ? "https://gitee.com/jayli22/autopunchapp/releases/download/" + tagName + "/" + fileName
                        : null;

                if (downloadUrl == null || downloadUrl.isEmpty()) {
                    AppLogger.log(TAG + ": Release 中未找到 APK 附件");
                    return null;
                }

                UpdateInfo info = new UpdateInfo(remoteVersion, changelog, downloadUrl, fileName);
                AppLogger.log(TAG + ": 远程版本=" + remoteVersion + ", 当前版本=" + currentVersion);
                if (info.isNewerThan(currentVersion)) {
                    AppLogger.log(TAG + ": 发现新版本 v" + remoteVersion);
                    return info;
                } else {
                    AppLogger.log(TAG + ": 当前已是最新版本");
                    return null;
                }
            }
        } catch (Exception e) {
            AppLogger.log(TAG + ": 检查更新异常: " + e.getMessage());
            return null;
        }
    }
}
