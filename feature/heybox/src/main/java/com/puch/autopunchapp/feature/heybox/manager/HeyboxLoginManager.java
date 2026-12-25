package com.puch.autopunchapp.feature.heybox.manager;

import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.api.HeyboxApiClient;
import com.puch.autopunchapp.feature.heybox.api.HeyboxDeviceTokenHelper;
import com.puch.autopunchapp.feature.heybox.config.HeyboxConstants;
import com.puch.autopunchapp.feature.heybox.model.HeyboxUserInfo;

import android.content.Context;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * 小黑盒登录管理器
 * 负责凭据校验、登录态检测、Cookie 组装
 */
public class HeyboxLoginManager {

    private static final String TAG = "HeyboxLoginManager";

    /**
     * 检查凭据是否已配置
     */
    public static boolean isConfigured(Context context) {
        AppSettings s = new AppSettings(context);
        return !s.getHeyboxCookie().isEmpty()
                && !s.getHeyboxId().isEmpty()
                && !s.getHeyboxDeviceId().isEmpty();
    }

    /**
     * 校验登录态：调用用户信息接口验证凭据有效性
     *
     * @return 校验结果
     */
    public static ValidationResult validateSession(Context context) {
        AppSettings s = new AppSettings(context);
        String cookie = s.getHeyboxCookie();
        String heyboxId = s.getHeyboxId();

        if (cookie.isEmpty() || heyboxId.isEmpty()) {
            return ValidationResult.failure(HeyboxConstants.LOG_COOKIE_MISSING);
        }

        try {
            HeyboxApiClient client = new HeyboxApiClient();
            HeyboxUserInfo info = client.getUserInfo(cookie, heyboxId);
            if (info != null && !info.username.isEmpty()) {
                AppLogger.log(TAG + ": 登录态有效，用户 " + info.username);
                return ValidationResult.success(info);
            }
            return ValidationResult.failure("登录态已失效，请重新配置凭据");
        } catch (IOException e) {
            AppLogger.log(TAG + ": 校验登录态异常: " + e.getMessage());
            return ValidationResult.failure("网络异常: " + e.getMessage());
        }
    }

    /**
     * 组装标准 Cookie 字符串
     */
    public static String buildCookie(Context context) {
        AppSettings s = new AppSettings(context);
        String pkey = extractPkey(s.getHeyboxCookie());
        String token = extractToken(s.getHeyboxCookie());
        String heyboxId = s.getHeyboxId();

        StringBuilder cookie = new StringBuilder();
        if (!pkey.isEmpty()) {
            cookie.append("pkey=").append(pkey).append(";");
        }
        if (!token.isEmpty()) {
            cookie.append("x_xhh_tokenid=").append(token).append(";");
        }
        if (!pkey.isEmpty()) {
            cookie.append("x_pkey=").append(pkey).append(";");
        }
        if (!heyboxId.isEmpty()) {
            cookie.append("x_heybox_id=").append(heyboxId).append(";");
        }
        return cookie.toString();
    }

    /**
     * 从现有 Cookie 中提取 pkey
     */
    public static String extractPkey(String cookie) {
        return HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_PKEY);
    }

    /**
     * 从现有 Cookie 中提取 x_xhh_tokenid
     */
    public static String extractToken(String cookie) {
        return HeyboxConstants.extractCookieValue(cookie, HeyboxConstants.COOKIE_KEY_TOKEN);
    }

    /**
     * 保存凭据（包含校验）
     */
    public static boolean saveCredentials(Context context, String pkey, String token, String heyboxId,
                                          String deviceId, String deviceModel, String osVersion) {
        if (pkey.isEmpty() || token.isEmpty() || heyboxId.isEmpty() || deviceId.isEmpty()) {
            AppLogger.log(TAG + ": 凭据不完整，拒绝保存");
            return false;
        }

        AppSettings s = new AppSettings(context);
        // 组装为 Cookie 格式存储
        String cookie = "pkey=" + pkey + ";x_xhh_tokenid=" + token;
        s.setHeyboxCookie(cookie);
        s.setHeyboxId(heyboxId);
        s.setHeyboxDeviceId(deviceId);
        s.setHeyboxDeviceModel(deviceModel);
        s.setHeyboxOsVersion(osVersion);

        AppLogger.log(TAG + ": 凭据已保存，heybox_id=" + heyboxId);
        return true;
    }

    /**
     * 清除登录凭据
     */
    public static void clearCredentials(Context context) {
        AppSettings s = new AppSettings(context);
        s.setHeyboxCookie("");
        s.setHeyboxId("");
        s.setHeyboxDeviceId("");
        AppLogger.log(TAG + ": 凭据已清除");
    }

    // ==================== 短信验证码登录 ====================

    private static final Pattern PHONE_CN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern PHONE_INTL = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    /**
     * 格式化手机号
     */
    public static String normalizePhone(String value) {
        String phone = value.trim();
        if (PHONE_CN.matcher(phone).matches()) {
            return "+86" + phone;
        }
        if (PHONE_INTL.matcher(phone).matches()) {
            return phone;
        }
        throw new IllegalArgumentException("手机号格式不正确，国内号码直接输入 11 位，海外号码需包含 + 和区号");
    }

    /**
     * 发送登录验证码
     *
     * @param context     上下文
     * @param phone       已格式化的手机号
     * @param deviceToken 设备令牌
     * @return 发送结果
     */
    public static HeyboxApiClient.SendCodeResult sendLoginCode(Context context, String phone, String deviceToken) {
        try {
            HeyboxApiClient client = new HeyboxApiClient();
            return client.sendLoginCode(phone, deviceToken);
        } catch (IOException e) {
            AppLogger.log(TAG + ": 发送验证码异常: " + e.getMessage());
            return new HeyboxApiClient.SendCodeResult(false, "网络异常: " + e.getMessage());
        }
    }

    /**
     * 验证登录验证码并完成登录
     *
     * @param context     上下文
     * @param phone       已格式化的手机号
     * @param code        验证码
     * @param deviceToken 设备令牌
     * @return 登录结果
     */
    public static SmsLoginResult verifyLoginCode(Context context, String phone, String code, String deviceToken) {
        try {
            HeyboxApiClient client = new HeyboxApiClient();
            HeyboxApiClient.SmsLoginResult result = client.verifyLoginCode(phone, code, deviceToken);
            if (!result.ok) {
                return SmsLoginResult.failure(result.message);
            }

            // 保存凭据
            AppSettings s = new AppSettings(context);
            String cookie = "pkey=" + result.pkey + ";x_xhh_tokenid=" + result.deviceToken;
            s.setHeyboxCookie(cookie);
            s.setHeyboxId(result.heyboxId);
            s.setHeyboxDeviceId(HeyboxDeviceTokenHelper.generateDeviceId());
            s.setHeyboxDeviceModel("Pixel 7");
            s.setHeyboxOsVersion("14");

            AppLogger.log(TAG + ": 短信登录成功，heybox_id=" + result.heyboxId);
            return SmsLoginResult.success(result);
        } catch (IOException e) {
            AppLogger.log(TAG + ": 登录异常: " + e.getMessage());
            return SmsLoginResult.failure("网络异常: " + e.getMessage());
        }
    }

    // ==================== 结果封装 ====================

    /**
     * 登录态校验结果
     */
    public static class ValidationResult {
        public final boolean valid;
        public final String message;
        public final HeyboxUserInfo userInfo;

        private ValidationResult(boolean valid, String message, HeyboxUserInfo userInfo) {
            this.valid = valid;
            this.message = message;
            this.userInfo = userInfo;
        }

        static ValidationResult success(HeyboxUserInfo info) {
            return new ValidationResult(true, "登录态有效", info);
        }

        static ValidationResult failure(String message) {
            return new ValidationResult(false, message, null);
        }
    }

    /**
     * 短信登录结果
     */
    public static class SmsLoginResult {
        public final boolean success;
        public final String message;
        public final HeyboxApiClient.SmsLoginResult data;

        private SmsLoginResult(boolean success, String message, HeyboxApiClient.SmsLoginResult data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public static SmsLoginResult success(HeyboxApiClient.SmsLoginResult data) {
            return new SmsLoginResult(true, "登录成功", data);
        }

        public static SmsLoginResult failure(String message) {
            return new SmsLoginResult(false, message, null);
        }
    }
}
