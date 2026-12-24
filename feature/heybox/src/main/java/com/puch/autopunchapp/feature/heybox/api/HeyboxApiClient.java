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
     * 执行签到（Native 端接口，简化版无签名）
     */
    public boolean sign(String cookie) throws IOException {
        Request request = new Request.Builder()
                .url(HeyboxConstants.SIGN_URL)
                .header("Cookie", cookie)
                .header("User-Agent", getNativeUserAgent())
                .post(new FormBody.Builder().build())
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String body = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(body);
            int code = json.optInt(HeyboxConstants.JSON_CODE, -1);
            if (code == 0) {
                return true;
            }
            String msg = json.optString(HeyboxConstants.JSON_MESSAGE, "");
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
     * 上报分享事件
     */
    public boolean shareEvent(String cookie, String shareType) throws IOException {
        FormBody body = new FormBody.Builder()
                .add("type", shareType)
                .build();

        Request request = new Request.Builder()
                .url(HeyboxConstants.SHARE_EVENT_URL)
                .header("Cookie", cookie)
                .header("User-Agent", getNativeUserAgent())
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            String respBody = response.body() != null ? response.body().string() : "";
            JSONObject json = new JSONObject(respBody);
            int code = json.optInt(HeyboxConstants.JSON_CODE, -1);
            if (code == 0) {
                return true;
            }
            String msg = json.optString(HeyboxConstants.JSON_MESSAGE, "");
            if (HeyboxConstants.isAlreadyCompleted(msg)) {
                return true;
            }
            AppLogger.log("小黑盒分享失败[" + shareType + "]: " + msg);
            return false;
        } catch (Exception e) {
            AppLogger.log("小黑盒分享异常[" + shareType + "]: " + e.getMessage());
            return false;
        }
    }

    /**
     * 构建 Web 端请求（带签名）
     */
    private Request buildWebRequest(String endpoint, String cookie, String heyboxId, FormBody body) {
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
                .header("Cookie", cookie);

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
            JSONObject data = json.optJSONObject(HeyboxConstants.JSON_DATA);
            if (data == null) return null;

            HeyboxUserInfo info = new HeyboxUserInfo();
            info.username = data.optString(HeyboxConstants.JSON_USERNAME, "");
            info.avatar = data.optString(HeyboxConstants.JSON_AVATAR, "");
            info.level = data.optInt(HeyboxConstants.JSON_LEVEL, 0);
            info.exp = data.optInt(HeyboxConstants.JSON_EXP, 0);
            info.hCoin = data.optInt(HeyboxConstants.JSON_HEYBOX_COIN, 0);
            info.continuousDays = data.optInt(HeyboxConstants.JSON_CONTINUOUS_DAYS, 0);
            return info;
        } catch (Exception e) {
            AppLogger.log("解析用户信息失败: " + e.getMessage());
            return null;
        }
    }

    private String getNativeUserAgent() {
        return "Mozilla/5.0 AppleWebKit/537.36 (KHTML, like Gecko) Chrome/41.0.2272.118 Safari/537.36 ApiMaxJia/1.0";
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
