package com.puch.autopunchapp.feature.heybox.api;

import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.config.HeyboxConstants;
import com.puch.autopunchapp.feature.heybox.model.HeyboxUserInfo;

import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;

import javax.crypto.Cipher;

import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * 小黑盒 API 客户端
 * 参考 Cansiny0320/heybox-daily 的请求格式与签名机制
 */
public class HeyboxApiClient {

    private static final String TAG = "HeyboxApiClient";
    private static final String WEB_HOST = "api.xiaoheihe.cn";
    private static final String APP_VERSION = "1.3.398";

    // 登录 RSA 公钥（来自 heybox-daily login-core.ts）
    private static final String LOGIN_PUBLIC_KEY =
            "-----BEGIN PUBLIC KEY-----\n" +
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDZgjVwAiKTjZ55nG+mW6r3TSU4\n" +
            "ECvNYqDMIS/bhCj2QaH5GI/KZb2TBp+CBvUj9SLFnmJQ0kzHzHoGZCQ88VevCffF\n" +
            "7JePGF9cmKQqotlfTKbV4oxV5iLz7JSG6b/Vg7AXtrTolNtWsa8HiB0tI0YClYaQ\n" +
            "lOXm4UxLeSxQwSFETwIDAQAB\n" +
            "-----END PUBLIC KEY-----";

    private final OkHttpClient client;
    private final AppSettings settings;

    public HeyboxApiClient() {
        this(null);
    }

    public HeyboxApiClient(AppSettings settings) {
        this.settings = settings;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    /**
     * 获取用户信息（Web 端接口）
     */
    public HeyboxUserInfo getUserInfo(String cookie, String heyboxId) throws IOException {
        String endpoint = "/task/list_v2/";
        Request request = buildWebRequest(endpoint, cookie, heyboxId, null);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            return parseUserInfo(body);
        }
    }

    /**
     * 获取签到状态
     */
    public boolean isSignedToday(String cookie) throws IOException {
        Config config = buildConfig(cookie);
        Request request = buildNativeRequest("/task/sign_v4/get_sign_state", config, null, null);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            String status = json.optString("status", "");
            if (!"ok".equals(status)) {
                AppLogger.log(TAG + ": 获取签到状态失败: " + json.optString("msg", status));
                return false;
            }
            JSONObject result = json.optJSONObject("result");
            if (result == null) return false;
            String state = result.optString("state", "");
            long signedDate = result.optLong("signed_date", 0);
            long today = (System.currentTimeMillis() / 1000 + 8 * 3600) / 86400;
            return ("ok".equals(state) || "ignore".equals(state)) && signedDate == today;
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取签到状态异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 执行签到（Native 端接口，带签名）
     */
    public boolean sign(String cookie) throws IOException {
        Config config = buildConfig(cookie);
        Request request = buildNativeRequest("/task/sign_v3/sign", config, null, null);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            String status = json.optString("status", "");
            if ("ok".equals(status)) {
                return true;
            }
            String msg = json.optString("msg", status);
            if (HeyboxConstants.isAlreadySigned(msg) || HeyboxConstants.isAlreadyCompleted(msg)) {
                AppLogger.log("小黑盒签到: " + HeyboxConstants.LOG_ALREADY_SIGNED);
                return true;
            }
            AppLogger.log("小黑盒签到失败: " + msg);
            return false;
        } catch (Exception e) {
            AppLogger.log("小黑盒签到异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 执行分享任务（完整流程：获取内容 -> show -> tap -> success 上报）
     */
    public boolean shareEvent(String cookie, String shareType) throws IOException {
        Config config = buildConfig(cookie);
        String heyboxId = config.heyboxId;

        try {
            ShareContent content = selectShareContent(cookie, heyboxId, shareType);
            if (content == null) {
                AppLogger.log("小黑盒分享: 未找到可分享的" + shareType);
                return false;
            }

            String sessionId = java.util.UUID.randomUUID().toString();
            String time = String.valueOf(System.currentTimeMillis() / 1000);

            String[] actions = {"show", "tap", "success"};
            for (String action : actions) {
                boolean ok = reportShareEvent(cookie, heyboxId, action, content, sessionId, time);
                if (!ok) {
                    AppLogger.log("小黑盒分享上报失败: action=" + action + ", type=" + shareType);
                    return false;
                }
                if ("tap".equals(action)) {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                }
            }

            AppLogger.log("小黑盒分享完成: " + shareType);
            return true;
        } catch (Exception e) {
            AppLogger.log("小黑盒分享异常[" + shareType + "]: " + e.getMessage());
            return false;
        }
    }

    /**
     * 构建 Web 端请求（带签名）
     */
    private Request buildWebRequest(String endpoint, String cookie, String heyboxId, FormBody body) {
        return buildWebRequest(endpoint, cookie, heyboxId, null, body);
    }

    private Request buildWebRequest(String endpoint, String cookie, String heyboxId,
                                    java.util.Map<String, String> extraQuery, FormBody body) {
        HeyboxWebSignature.SignatureResult sig = HeyboxWebSignature.sign(endpoint);

        HttpUrl.Builder urlBuilder = new HttpUrl.Builder()
                .scheme("https")
                .host(WEB_HOST)
                .addPathSegments(endpoint.startsWith("/") ? endpoint.substring(1) : endpoint);

        // 基础查询参数
        urlBuilder.addQueryParameter("app", "heybox");
        urlBuilder.addQueryParameter("os_type", "web");
        urlBuilder.addQueryParameter("x_app", "heybox");
        urlBuilder.addQueryParameter("x_client_type", "web");
        urlBuilder.addQueryParameter("x_os_type", "Android");
        urlBuilder.addQueryParameter("x_client_version", APP_VERSION);
        urlBuilder.addQueryParameter("version", "999.0.4");
        urlBuilder.addQueryParameter("heybox_id", heyboxId);

        // 额外 query 参数
        if (extraQuery != null) {
            for (java.util.Map.Entry<String, String> entry : extraQuery.entrySet()) {
                urlBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        // 签名参数
        urlBuilder.addQueryParameter("hkey", sig.hkey);
        urlBuilder.addQueryParameter("_time", sig.time);
        urlBuilder.addQueryParameter("nonce", sig.nonce);

        String deviceModel = settings != null ? settings.getHeyboxDeviceModel() : "Pixel 7";
        String osVersion = settings != null ? settings.getHeyboxOsVersion() : "14";

        Request.Builder reqBuilder = new Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", String.format(Locale.ROOT,
                        "Mozilla/5.0 (Linux; Android %s; %s; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/143.0.7499.192 Mobile Safari/537.36",
                        osVersion, deviceModel))
                .header("Accept", "application/json, text/plain, */*")
                .header("Origin", "https://web.xiaoheihe.cn")
                .header("Referer", "https://web.xiaoheihe.cn/")
                .header("X-Requested-With", "com.max.xiaoheihe")
                .header("Cookie", cookie + ";x_pkey=" + HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_PKEY) + ";x_heybox_id=" + heyboxId);

        if (body != null) {
            reqBuilder.header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8");
            reqBuilder.post(body);
        } else {
            reqBuilder.get();
        }

        return reqBuilder.build();
    }

    /**
     * 构建上报请求（data.xiaoheihe.cn）
     */
    private Request buildReportRequest(String cookie, String heyboxId,
                                       java.util.Map<String, String> extraQuery, FormBody body) {
        HeyboxWebSignature.SignatureResult sig = HeyboxWebSignature.sign("/account/data_report/");

        HttpUrl.Builder urlBuilder = new HttpUrl.Builder()
                .scheme("https")
                .host("data.xiaoheihe.cn")
                .addPathSegments("account/data_report/");

        // 基础查询参数
        urlBuilder.addQueryParameter("app", "heybox");
        urlBuilder.addQueryParameter("os_type", "web");
        urlBuilder.addQueryParameter("x_app", "heybox");
        urlBuilder.addQueryParameter("x_client_type", "web");
        urlBuilder.addQueryParameter("x_os_type", "Android");
        urlBuilder.addQueryParameter("x_client_version", APP_VERSION);
        urlBuilder.addQueryParameter("version", "999.0.4");
        urlBuilder.addQueryParameter("heybox_id", heyboxId);

        // 额外 query 参数
        if (extraQuery != null) {
            for (java.util.Map.Entry<String, String> entry : extraQuery.entrySet()) {
                urlBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        // 签名参数
        urlBuilder.addQueryParameter("hkey", sig.hkey);
        urlBuilder.addQueryParameter("_time", sig.time);
        urlBuilder.addQueryParameter("nonce", sig.nonce);

        String deviceModel = settings != null ? settings.getHeyboxDeviceModel() : "Pixel 7";
        String osVersion = settings != null ? settings.getHeyboxOsVersion() : "14";

        Request.Builder reqBuilder = new Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", String.format(Locale.ROOT,
                        "Mozilla/5.0 (Linux; Android %s; %s; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/143.0.7499.192 Mobile Safari/537.36",
                        osVersion, deviceModel))
                .header("Accept", "application/json, text/plain, */*")
                .header("Origin", "https://web.xiaoheihe.cn")
                .header("Referer", "https://web.xiaoheihe.cn/")
                .header("X-Requested-With", "com.max.xiaoheihe")
                .header("Cookie", cookie + ";x_pkey=" + HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_PKEY) + ";x_heybox_id=" + heyboxId);

        if (body != null) {
            reqBuilder.header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8");
            reqBuilder.post(body);
        } else {
            reqBuilder.get();
        }

        return reqBuilder.build();
    }

    private HeyboxUserInfo parseUserInfo(String jsonStr) {
        try {
            JSONObject json = new JSONObject(jsonStr);
            JSONObject result = json.optJSONObject("result");
            if (result == null) return null;
            JSONObject user = result.optJSONObject("user");
            if (user == null) return null;

            HeyboxUserInfo info = new HeyboxUserInfo();
            info.username = user.optString("nickname", "");
            if (info.username.isEmpty()) {
                info.username = user.optString("username", "");
            }
            info.avatar = user.optString("avatar", "");

            JSONObject levelInfo = user.optJSONObject("level_info");
            if (levelInfo != null) {
                info.level = levelInfo.optInt("level", 0);
                info.exp = levelInfo.optInt("exp", 0);
                info.maxExp = levelInfo.optInt("max_exp", 0);
                info.hCoin = levelInfo.optInt("coin", 0);
            }
            return info;
        } catch (Exception e) {
            AppLogger.log("解析用户信息失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 获取连续签到天数
     */
    public int getContinuousDays(String cookie) throws IOException {
        Config config = buildConfig(cookie);
        Request request = buildNativeRequest("/task/sign_v4/get_sign_state", config, null, null);
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) return 0;
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            JSONObject result = json.optJSONObject("result");
            if (result == null) {
                AppLogger.log(TAG + ": 获取连续签到天数: result 为空, body=" + body);
                return 0;
            }
            AppLogger.log(TAG + ": 连续签到 result=" + result.toString());
            // sign_in_streak 在 result.popup.data 中
            int days = 0;
            JSONObject popup = result.optJSONObject("popup");
            if (popup != null) {
                JSONObject data = popup.optJSONObject("data");
                if (data != null) {
                    days = data.optInt("sign_in_streak", 0);
                }
            }
            AppLogger.log(TAG + ": 连续签到 sign_in_streak=" + days);
            return days;
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取连续签到天数异常: " + e.getMessage());
            return 0;
        }
    }

    private String getNativeUserAgent() {
        return "Mozilla/5.0 AppleWebKit/537.36 (KHTML, like Gecko) Chrome/41.0.2272.118 Safari/537.36 ApiMaxJia/1.0";
    }

    // ==================== 分享任务相关 ====================

    private static class ShareContent {
        final String src;
        String linkId;
        String appId;
        String hSrc;

        ShareContent(String src) {
            this.src = src;
        }
    }

    private ShareContent selectShareContent(String cookie, String heyboxId, String shareType) throws IOException {
        switch (shareType) {
            case "post":
                return selectSharePost(cookie, heyboxId);
            case "game":
                return selectShareGame(cookie, heyboxId);
            case "review":
                return selectShareReview(cookie, heyboxId);
            default:
                return null;
        }
    }

    private ShareContent selectSharePost(String cookie, String heyboxId) throws IOException {
        java.util.Map<String, String> query = new java.util.HashMap<>();
        query.put("offset", "0");
        query.put("limit", "20");
        query.put("pull", "1");
        query.put("last_pull", "1");
        Request request = buildWebRequest("/bbs/app/feeds", cookie, heyboxId, query, null);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) return null;
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            JSONObject result = json.optJSONObject("result");
            if (result == null) return null;
            org.json.JSONArray links = result.optJSONArray("links");
            if (links == null) return null;
            for (int i = 0; i < links.length(); i++) {
                JSONObject item = links.optJSONObject(i);
                if (item == null) continue;
                String linkId = item.optString("linkid", "");
                if (linkId.isEmpty()) linkId = item.optString("link_id", "");
                String hSrc = item.optString("h_src", "");
                if (!linkId.isEmpty() && !hSrc.isEmpty()) {
                    ShareContent c = new ShareContent("link");
                    c.linkId = linkId;
                    c.hSrc = hSrc;
                    return c;
                }
            }
            return null;
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取分享帖子异常: " + e.getMessage());
            return null;
        }
    }

    private ShareContent selectShareGame(String cookie, String heyboxId) throws IOException {
        Request request = buildWebRequest("/game/all_recommend/v2", cookie, heyboxId, null, null);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) return null;
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            JSONObject result = json.optJSONObject("result");
            if (result == null) return null;
            java.util.List<ShareContent> games = new java.util.ArrayList<>();
            findGamesIn(result, games);
            return games.isEmpty() ? null : games.get(0);
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取分享游戏异常: " + e.getMessage());
            return null;
        }
    }

    private void findGamesIn(Object node, java.util.List<ShareContent> output) {
        if (node == null) return;
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            String appId = obj.optString("appid", "");
            String hSrc = obj.optString("h_src", "");
            if (!appId.isEmpty() && !hSrc.isEmpty() && !output.stream().anyMatch(g -> appId.equals(g.appId))) {
                ShareContent c = new ShareContent("game_detail");
                c.appId = appId;
                c.hSrc = hSrc;
                output.add(c);
            }
            for (java.util.Iterator<String> it = obj.keys(); it.hasNext(); ) {
                String key = it.next();
                findGamesIn(obj.opt(key), output);
            }
        } else if (node instanceof org.json.JSONArray) {
            org.json.JSONArray arr = (org.json.JSONArray) node;
            for (int i = 0; i < arr.length(); i++) {
                findGamesIn(arr.opt(i), output);
            }
        }
    }

    private ShareContent selectShareReview(String cookie, String heyboxId) throws IOException {
        // 先获取游戏列表，取第一个游戏
        ShareContent firstGame = selectShareGame(cookie, heyboxId);
        if (firstGame == null || firstGame.appId == null) return null;

        // 获取该游戏的评论列表
        java.util.Map<String, String> query = new java.util.HashMap<>();
        query.put("appid", firstGame.appId);
        query.put("api_version", "4");
        query.put("offset", "0");
        query.put("limit", "20");
        Request request = buildWebRequest("/bbs/app/link/game/comments", cookie, heyboxId, query, null);

        String reviewUserId = null;
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) return null;
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            JSONObject result = json.optJSONObject("result");
            if (result == null) return null;
            org.json.JSONArray links = result.optJSONArray("links");
            if (links != null) {
                for (int i = 0; i < links.length(); i++) {
                    JSONObject item = links.optJSONObject(i);
                    if (item == null) continue;
                    String linkId = item.optString("linkid", "");
                    if (linkId.isEmpty()) linkId = item.optString("link_id", "");
                    String userId = item.optString("userid", "");
                    if (!linkId.isEmpty() && !userId.isEmpty()) {
                        reviewUserId = userId;
                        break;
                    }
                }
            }
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取游戏评论异常: " + e.getMessage());
            return null;
        }
        if (reviewUserId == null) return null;

        // 获取评论分享数据
        java.util.Map<String, String> detailQuery = new java.util.HashMap<>();
        detailQuery.put("appid", firstGame.appId);
        detailQuery.put("userid", reviewUserId);
        Request detailRequest = buildWebRequest("/game/comment/share_data/", cookie, heyboxId, detailQuery, null);

        try (Response response = client.newCall(detailRequest).execute()) {
            if (!response.isSuccessful()) return null;
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            JSONObject result = json.optJSONObject("result");
            if (result == null) return null;
            JSONObject commentDetail = result.optJSONObject("comment_detail");
            if (commentDetail == null) return null;
            String linkId = commentDetail.optString("linkid", "");
            if (linkId.isEmpty()) return null;
            ShareContent c = new ShareContent("game_comment");
            c.linkId = linkId;
            return c;
        } catch (Exception e) {
            AppLogger.log(TAG + ": 获取评论分享数据异常: " + e.getMessage());
            return null;
        }
    }

    private boolean reportShareEvent(String cookie, String heyboxId, String action,
                                     ShareContent content, String sessionId, String time) throws IOException {
        java.util.Map<String, Object> event = buildShareEventMap(action, content, sessionId, time);
        java.util.List<java.util.Map<String, Object>> events = new java.util.ArrayList<>();
        events.add(event);

        HeyboxReportEncryptor.EncryptedReport report = HeyboxReportEncryptor.encryptReport(events);

        java.util.Map<String, String> query = new java.util.HashMap<>();
        query.put("type", "104");
        query.put("time_", report.time);
        query.put("session_id", sessionId);

        FormBody body = new FormBody.Builder()
                .add("data", report.data)
                .add("key", report.key)
                .add("sid", report.sid)
                .build();

        Request request = buildReportRequest(cookie, heyboxId, query, body);

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                AppLogger.log(TAG + ": 上报分享行为 HTTP 错误: " + response.code());
                return false;
            }
            String respBody = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(respBody);
            String status = json.optString("status", "");
            return "ok".equals(status);
        } catch (Exception e) {
            AppLogger.log(TAG + ": 上报分享行为异常: " + e.getMessage());
            return false;
        }
    }

    private java.util.Map<String, Object> buildShareEventMap(String action, ShareContent content,
                                                              String sessionId, String time) {
        java.util.Map<String, Object> event = new java.util.HashMap<>();
        event.put("type", "tap".equals(action) ? "4" : "3");
        event.put("path", "/share/behavior/" + action);
        event.put("time", time);

        java.util.Map<String, Object> addition = new java.util.HashMap<>();
        addition.put("src", content.src);
        if (content.linkId != null) addition.put("link_id", content.linkId);
        if (content.appId != null) addition.put("app_id", content.appId);
        if (content.hSrc != null) addition.put("h_src", content.hSrc);
        if (!"show".equals(action)) {
            addition.put("plat", "WechatSession");
        }
        addition.put("h_session_id", sessionId);

        event.put("addition", addition);
        return event;
    }

    // ==================== 短信登录相关接口 ====================

    /**
     * 发送登录验证码结果
     */
    public static class SendCodeResult {
        public final boolean success;
        public final String message;

        public SendCodeResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    /**
     * 发送登录验证码
     *
     * @param phone        手机号（已格式化，如 +86138xxxxxxxx）
     * @param deviceToken  设备令牌
     * @return 发送结果
     */
    public SendCodeResult sendLoginCode(String phone, String deviceToken) throws IOException {
        String endpoint = "/account/get_login_code/";
        Config config = createLoginConfig(deviceToken);
        Request request = buildNativeRequest(endpoint, config, null,
                new FormBody.Builder()
                        .add("phone_num", encryptPhone(phone))
                        .build());

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            String status = json.optString("status", "");
            if ("ok".equals(status)) {
                return new SendCodeResult(true, "");
            }
            String msg = json.optString("msg", status);
            AppLogger.log(TAG + ": 发送验证码失败: " + msg);
            return new SendCodeResult(false, msg);
        } catch (Exception e) {
            AppLogger.log(TAG + ": 发送验证码异常: " + e.getMessage());
            return new SendCodeResult(false, e.getMessage());
        }
    }

    /**
     * 验证登录验证码，完成登录
     *
     * @param phone        手机号
     * @param code         验证码
     * @param deviceToken  设备令牌
     * @return 登录结果，包含 pkey 和 heybox_id；失败时 message 包含服务端返回的具体原因
     */
    public SmsLoginResult verifyLoginCode(String phone, String code, String deviceToken) throws IOException {
        if (!code.matches("^\\d{4,8}$")) {
            throw new IllegalArgumentException("验证码应为 4 至 8 位数字");
        }

        String endpoint = "/account/login_code/";
        Config config = createLoginConfig(deviceToken);

        // Native query 参数（不含签名）
        java.util.Map<String, String> extra = new java.util.HashMap<>();
        extra.put("code", code);
        extra.put("is_new_device", "1");

        Request request = buildNativeRequest(endpoint, config, extra,
                new FormBody.Builder()
                        .add("phone_num", encryptPhone(phone))
                        .build());

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            String status = json.optString("status", "");
            if (!"ok".equals(status)) {
                String msg = json.optString("msg", status);
                AppLogger.log(TAG + ": 登录失败: " + msg);
                return SmsLoginResult.failure(msg);
            }

            JSONObject result = json.optJSONObject("result");
            if (result == null) {
                AppLogger.log(TAG + ": 登录响应缺少 result");
                return SmsLoginResult.failure("登录响应格式异常");
            }

            JSONObject profile = result.optJSONObject("profile");
            JSONObject accountDetail = result.optJSONObject("account_detail");
            String pkey = result.optString("pkey", "");
            String heyboxId = profile != null ? profile.optString("heybox_id", "") : "";
            String userId = accountDetail != null ? accountDetail.optString("userid", "") : "";
            String nickname = profile != null ? profile.optString("nickname", "") : "";
            String avatar = profile != null ? profile.optString("avatar", "") : "";

            // 校验凭据有效性
            if (pkey.isEmpty() || heyboxId.isEmpty() || !heyboxId.equals(userId)) {
                AppLogger.log(TAG + ": 登录响应凭据无效");
                return SmsLoginResult.failure("登录响应凭据无效");
            }

            return new SmsLoginResult(pkey, heyboxId, nickname, avatar, deviceToken);
        } catch (Exception e) {
            AppLogger.log(TAG + ": 验证验证码异常: " + e.getMessage());
            return SmsLoginResult.failure(e.getMessage());
        }
    }

    /**
     * 使用 RSA 公钥加密手机号
     */
    private String encryptPhone(String phone) {
        try {
            java.security.spec.X509EncodedKeySpec spec = new java.security.spec.X509EncodedKeySpec(
                    java.util.Base64.getDecoder().decode(extractBase64Key(LOGIN_PUBLIC_KEY))
            );
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA");
            java.security.PublicKey pubKey = kf.generatePublic(spec);

            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.ENCRYPT_MODE, pubKey);
            byte[] encrypted = cipher.doFinal(phone.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP);
        } catch (Exception e) {
            AppLogger.log(TAG + ": 加密手机号失败: " + e.getMessage());
            throw new RuntimeException("加密手机号失败", e);
        }
    }

    private String extractBase64Key(String pem) {
        return pem.replaceAll("-----BEGIN PUBLIC KEY-----", "")
                .replaceAll("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
    }

    /**
     * 构建 Native 端请求（含签名）
     */
    private Request buildNativeRequest(String endpoint, Config config,
                                       java.util.Map<String, String> extraQuery, FormBody body) {
        HttpUrl.Builder urlBuilder = new HttpUrl.Builder()
                .scheme("https")
                .host(WEB_HOST)
                .addPathSegments(endpoint.startsWith("/") ? endpoint.substring(1) : endpoint);

        // Native 基础 query 参数（对齐 heybox-daily client.native）
        urlBuilder.addQueryParameter("heybox_id", config.heyboxId);
        urlBuilder.addQueryParameter("imei", config.deviceId);
        urlBuilder.addQueryParameter("device_info", "PKJ110");
        urlBuilder.addQueryParameter("os_type", "Android");
        urlBuilder.addQueryParameter("x_os_type", "Android");
        urlBuilder.addQueryParameter("x_client_type", "mobile");
        urlBuilder.addQueryParameter("os_version", "17");
        urlBuilder.addQueryParameter("version", APP_VERSION);
        urlBuilder.addQueryParameter("build", "1142");
        urlBuilder.addQueryParameter("dw", "360");
        urlBuilder.addQueryParameter("channel", "heybox");
        urlBuilder.addQueryParameter("x_app", "heybox");
        urlBuilder.addQueryParameter("time_zone", "Asia/Shanghai");

        // 额外 query 参数（如 code, is_new_device）
        if (extraQuery != null) {
            for (java.util.Map.Entry<String, String> entry : extraQuery.entrySet()) {
                urlBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        // Native 签名
        long now = System.currentTimeMillis() / 1000;
        String debugInfo = config.deviceId + config.heyboxId;
        HeyboxNativeSignature.NativeSignature sig = HeyboxNativeSignature.signNative(
                endpoint, now, debugInfo, "17", APP_VERSION);
        urlBuilder.addQueryParameter("_time", sig._time);
        urlBuilder.addQueryParameter("nonce", sig.nonce);
        urlBuilder.addQueryParameter("hkey", sig.hkey);
        urlBuilder.addQueryParameter("_rnd", sig._rnd);

        Request.Builder builder = new Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", getNativeUserAgent())
                .header("Accept", "application/json")
                .header("Referer", "http://api.maxjia.com/")
                .header("Cookie", "pkey=" + config.pkey + "; x_xhh_tokenid=" + config.token);

        if (body != null) {
            builder.header("Content-Type", "application/x-www-form-urlencoded");
            builder.post(body);
        } else {
            builder.get();
        }

        return builder.build();
    }

    private Config createLoginConfig(String deviceToken) {
        return new Config("-1", "", HeyboxDeviceTokenHelper.generateDeviceId(), deviceToken);
    }

    private Config buildConfig(String cookie) {
        String pkey = HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_PKEY);
        String token = HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_TOKEN);
        String heyboxId = settings != null ? settings.getHeyboxId() : "";
        String deviceId = settings != null ? settings.getHeyboxDeviceId() : "";
        if (heyboxId.isEmpty()) heyboxId = "-1";
        if (deviceId.isEmpty()) deviceId = HeyboxDeviceTokenHelper.generateDeviceId();
        return new Config(heyboxId, pkey, deviceId, token);
    }

    /**
     * 短信登录结果
     */
    public static class SmsLoginResult {
        public final boolean ok;
        public final String pkey;
        public final String heyboxId;
        public final String nickname;
        public final String avatar;
        public final String deviceToken;
        public final String message;

        public SmsLoginResult(String pkey, String heyboxId, String nickname, String avatar, String deviceToken) {
            this(true, pkey, heyboxId, nickname, avatar, deviceToken, "");
        }

        public SmsLoginResult(boolean ok, String pkey, String heyboxId, String nickname, String avatar, String deviceToken, String message) {
            this.ok = ok;
            this.pkey = pkey;
            this.heyboxId = heyboxId;
            this.nickname = nickname;
            this.avatar = avatar;
            this.deviceToken = deviceToken;
            this.message = message;
        }

        public static SmsLoginResult failure(String message) {
            return new SmsLoginResult(false, "", "", "", "", "", message);
        }
    }

    private static class Config {
        final String heyboxId;
        final String pkey;
        final String deviceId;
        final String token;

        Config(String heyboxId, String pkey, String deviceId, String token) {
            this.heyboxId = heyboxId;
            this.pkey = pkey;
            this.deviceId = deviceId;
            this.token = token;
        }
    }
}
