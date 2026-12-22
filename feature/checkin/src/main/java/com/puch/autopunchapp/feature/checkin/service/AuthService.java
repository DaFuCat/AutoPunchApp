package com.puch.autopunchapp.feature.checkin.service;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.feature.checkin.config.CheckinConfig;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.util.CaptchaOcr;
import com.puch.autopunchapp.feature.checkin.service.helper.CaptchaInputHelper;
import com.puch.autopunchapp.core.util.Sm2Crypto;

import android.content.Context;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;

/**
 * 鉴权服务：负责登录、验证码、Token 管理
 * 单一职责：只处理与身份认证相关的逻辑
 */
public class AuthService {

    private final Context context;
    private final ApiClient apiClient;
    private final AppSettings settings;
    private final CaptchaOcr captchaOcr;

    public AuthService(Context context, ApiClient apiClient, AppSettings settings) {
        this.context = context.getApplicationContext();
        this.apiClient = apiClient;
        this.settings = settings;
        this.captchaOcr = new CaptchaOcr(apiClient.getHttpClient(), settings);
    }

    /**
     * 执行自动登录，带验证码重试机制
     */
    public boolean performLogin() {
        String username = settings.getUsername();
        String password = settings.getPassword();
        if (username.isEmpty() || password.isEmpty()) {
            AppLogger.log("用户名或密码未配置");
            return false;
        }

        AppLogger.log("尝试自动登录...");
        for (int attempt = 1; attempt <= CheckinConfig.MAX_CAPTCHA_RETRIES; attempt++) {
            try {
                AppLogger.log("正在获取验证码... (尝试 " + attempt + "/" + CheckinConfig.MAX_CAPTCHA_RETRIES + ")");
                Request captchaRequest = new Request.Builder()
                        .url(CheckinConfig.LOGIN_CAPTCHA_URL)
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .get()
                        .build();
                String captchaBody = apiClient.signAndExecute(captchaRequest);
                String uuid = ApiClient.extractJsonField(captchaBody, "uuid");
                String imgBase64 = ApiClient.extractJsonField(captchaBody, "img");
                AppLogger.log("uuid: " + uuid);

                String captchaCode;
                try {
                    CaptchaOcr.OcrResult ocrResult = captchaOcr.recognizeAndSolveWithDetail(imgBase64);
                    AppLogger.log("OCR 原始识别: " + ocrResult.rawText);
                    AppLogger.log("OCR 识别结果: " + ocrResult.result);
                    captchaCode = ocrResult.result;
                } catch (Exception ocrEx) {
                    AppLogger.log("OCR 识别失败: " + ocrEx.getMessage() + "，切换到手动输入...");
                    captchaCode = CaptchaInputHelper.getInstance().requestInput(context, imgBase64);
                    if (captchaCode == null || captchaCode.isEmpty()) {
                        AppLogger.log("用户取消手动输入验证码");
                        return false;
                    }
                    AppLogger.log("手动输入验证码: " + captchaCode);
                }

                AppLogger.log("正在加密密码并登录...");
                String encryptedPassword = Sm2Crypto.encrypt(password);
                String jsonBody = "{"
                        + "\"username\":\"" + username + "\","
                        + "\"password\":\"" + encryptedPassword + "\","
                        + "\"code\":\"" + captchaCode + "\","
                        + "\"uuid\":\"" + uuid + "\""
                        + "}";
                RequestBody requestBody = RequestBody.create(
                        jsonBody, MediaType.parse("application/json;charset=utf-8"));
                Request loginRequest = new Request.Builder()
                        .url(CheckinConfig.LOGIN_URL)
                        .header("Content-Type", "application/json;charset=utf-8")
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .post(requestBody)
                        .build();
                String responseBody = apiClient.signAndExecute(loginRequest);
                String token = ApiClient.extractJsonField(responseBody, "token");

                if (token != null && !token.isEmpty()) {
                    settings.setAuthorization("Bearer " + token);
                    AppLogger.log("登录成功，Token 已更新");
                    fetchAndSaveUserId();
                    return true;
                } else {
                    String msg = ApiClient.extractJsonField(responseBody, "msg");
                    AppLogger.log("登录失败: " + (msg != null ? msg : "未知错误"));
                    if (msg != null && (msg.contains("验证码") || msg.contains("captcha") || msg.contains("code"))) {
                        if (attempt < CheckinConfig.MAX_CAPTCHA_RETRIES) {
                            AppLogger.log("2 秒后重新获取验证码...");
                            Thread.sleep(CheckinConfig.CAPTCHA_RETRY_DELAY_MS);
                            continue;
                        }
                    }
                    return false;
                }
            } catch (Exception e) {
                AppLogger.log("自动登录异常: " + e.getMessage());
                if (attempt < CheckinConfig.MAX_CAPTCHA_RETRIES) {
                    try {
                        AppLogger.log("2 秒后重新获取验证码...");
                        Thread.sleep(CheckinConfig.CAPTCHA_RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 登录成功后获取用户ID并保存
     * 用于设备绑定查询（sUserKaoqin 接口需要 userId 而非 username）
     */
    private void fetchAndSaveUserId() {
        try {
            String userInfoUrl = CheckinConfig.USER_INFO_URL;
            Request request = new Request.Builder()
                    .url(userInfoUrl)
                    .header("Authorization", settings.getAuthorization())
                    .header("User-Agent", AppConfig.USER_AGENT)
                    .get()
                    .build();
            String body = apiClient.signAndExecute(request);
            String userId = ApiClient.extractJsonField(body, "userId");
            if (userId != null && !userId.isEmpty()) {
                settings.setUserId(userId);
                AppLogger.log("用户ID已获取: " + userId);
            } else {
                // 兼容：有些响应中字段名可能是 id
                userId = ApiClient.extractJsonField(body, "id");
                if (userId != null && !userId.isEmpty()) {
                    settings.setUserId(userId);
                    AppLogger.log("用户ID已获取: " + userId);
                }
            }
        } catch (Exception e) {
            AppLogger.log("获取用户ID失败: " + e.getMessage());
        }
    }

    /**
     * 确保已登录，如果 Token 为空则尝试自动登录
     */
    public boolean ensureLoggedIn() {
        if (settings.getAuthorization().isEmpty()) {
            return performLogin();
        }
        return true;
    }

    /**
     * 清除登录状态
     */
    public void clearAuth() {
        settings.setAuthorization("");
        settings.setUserId("");
    }
}
