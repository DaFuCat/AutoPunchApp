package com.puch.autopunchapp.core.network;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.util.AppLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用更新检查器
 * 通过 Gitee Releases API 获取发行版，并按更新通道筛选。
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
     * 同步检查是否有新版本
     * 建议在后台线程中调用
     *
     * @param currentVersion     当前版本号，如 "0.8.0-alpha.2"
     * @param includePrereleases 是否接收 alpha、beta、rc 等预览版本
     * @return 有更新时返回 UpdateInfo，无更新或出错返回 null
     */
    public UpdateInfo checkForUpdate(String currentVersion, boolean includePrereleases) {
        try {
            Request request = new Request.Builder()
                    .url(AppConfig.RELEASES_API_URL)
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

                JSONArray releases = new JSONArray(body);
                List<UpdateInfo> candidates = new ArrayList<>();
                for (int releaseIndex = 0; releaseIndex < releases.length(); releaseIndex++) {
                    JSONObject release = releases.optJSONObject(releaseIndex);
                    if (release == null) {
                        continue;
                    }
                    String tagName = release.optString("tag_name", "");
                    UpdateVersion remoteVersion = UpdateVersion.parseTag(tagName);
                    if (remoteVersion == null) {
                        continue;
                    }
                    boolean prerelease = release.optBoolean("prerelease", false)
                            || remoteVersion.isPrerelease();
                    if (!includePrereleases && prerelease) {
                        continue;
                    }

                    JSONArray assets = release.optJSONArray("assets");
                    if (assets == null) {
                        continue;
                    }
                    String fileName = null;
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.optJSONObject(i);
                        if (asset == null) {
                            continue;
                        }
                        String name = asset.optString("name", "");
                        if (name.endsWith(".apk")) {
                            fileName = name;
                            break;
                        }
                    }
                    if (fileName == null) {
                        continue;
                    }

                    // 构造直接下载链接，避免 browser_download_url 的页面跳转
                    String downloadUrl = AppConfig.GITEE_RELEASE_DOWNLOAD_BASE + tagName + "/" + fileName;
                    candidates.add(new UpdateInfo(remoteVersion.toString(),
                            release.optString("body", "暂无更新说明"), downloadUrl, fileName));
                }

                UpdateInfo best = ReleaseSelector.selectBest(candidates, currentVersion, includePrereleases);
                if (best != null) {
                    AppLogger.log(TAG + ": 发现新版本 v" + best.getVersionName()
                            + "（" + (includePrereleases ? "预览通道" : "稳定通道") + "）");
                    return best;
                }
                AppLogger.log(TAG + ": 当前已是最新版本（"
                        + (includePrereleases ? "预览通道" : "稳定通道") + "）");
                return null;
            }
        } catch (Exception e) {
            AppLogger.log(TAG + ": 检查更新异常: " + e.getMessage());
            return null;
        }
    }
}
