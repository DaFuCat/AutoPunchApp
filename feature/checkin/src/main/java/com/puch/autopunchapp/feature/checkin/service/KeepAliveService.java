package com.puch.autopunchapp.feature.checkin.service;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.feature.checkin.config.CheckinConfig;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.util.VpnHelper;

import android.content.Context;

import okhttp3.Request;

/**
 * 保活服务：负责心跳检测和 Token 过期预警
 * 单一职责：只处理保活相关的 HTTP 请求
 */
public class KeepAliveService {

    private final Context context;
    private final ApiClient apiClient;
    private final AppSettings settings;
    private final AuthService authService;

    public KeepAliveService(Context context, ApiClient apiClient, AppSettings settings, AuthService authService) {
        this.context = context.getApplicationContext();
        this.apiClient = apiClient;
        this.settings = settings;
        this.authService = authService;
    }

    /**
     * 发送保活请求，如果 Token 过期则尝试自动登录
     */
    public void keepAlive() {
        String authorization = settings.getAuthorization();
        if (authorization.isEmpty()) {
            AppLogger.log("Authorization 为空，跳过保活");
            return;
        }
        try {
            Request request = new Request.Builder()
                    .url(CheckinConfig.RECORDS_URL)
                    .header("Authorization", authorization)
                    .header("User-Agent", AppConfig.USER_AGENT)
                    .get()
                    .build();

            String body = apiClient.execute(request);
            int code = ApiClient.parseBusinessCode(body);
            if (code == 401) {
                AppLogger.log("保活失败: Authorization 已过期，尝试自动登录...");
                if (authService.performLogin()) {
                    AppLogger.log("自动登录成功，保活继续");
                } else {
                    AppLogger.log("自动登录失败");
                }
            } else {
                AppLogger.log("保活状态: " + code);
            }
        } catch (Exception e) {
            AppLogger.log("保活失败: " + e.getMessage());
            if (VpnHelper.isNetworkConnectionError(e)) {
                VpnHelper.launchEasyConnect(context);
            }
        }
    }
}
