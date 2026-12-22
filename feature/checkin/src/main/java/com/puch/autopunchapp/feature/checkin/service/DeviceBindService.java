package com.puch.autopunchapp.feature.checkin.service;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.feature.checkin.config.CheckinConfig;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;

/**
 * 设备绑定服务：负责检查并绑定打卡设备信息
 * 模拟官方APP的 deviceInfo 绑定逻辑，解决非常用设备问题
 */
public class DeviceBindService {

    private final ApiClient apiClient;
    private final AppSettings settings;
    private final AuthService authService;

    public DeviceBindService(ApiClient apiClient, AppSettings settings, AuthService authService) {
        this.apiClient = apiClient;
        this.settings = settings;
        this.authService = authService;
    }

    /**
     * 确保设备已绑定到当前用户账号
     * 如果服务器未记录该设备，则自动执行绑定
     *
     * @return true-设备已绑定或绑定成功；false-绑定失败或跳过
     */
    public boolean ensureDeviceBound() {
        String authorization = settings.getAuthorization();
        if (authorization.isEmpty()) {
            AppLogger.log("Authorization 为空，跳过设备绑定检查");
            return false;
        }

        String employeeId = settings.getUserId();
        if (employeeId.isEmpty()) {
            employeeId = settings.getUsername();
        }
        if (employeeId.isEmpty()) {
            AppLogger.log("用户ID为空，无法检查设备绑定状态");
            return false;
        }

        String deviceId = settings.getDeviceId();
        if (deviceId.isEmpty() || !deviceId.startsWith("webview.")) {
            AppLogger.log("设备ID无效或不是webview格式，跳过设备绑定: " + deviceId);
            return false;
        }

        try {
            String boundDeviceId = queryDeviceInfo(employeeId, authorization);
            if (boundDeviceId != null && !boundDeviceId.isEmpty()) {
                AppLogger.log("设备已绑定: " + boundDeviceId);
                return true;
            }

            AppLogger.log("服务器未记录设备信息，尝试绑定设备: " + deviceId);
            return bindDevice(deviceId, authorization);
        } catch (Exception e) {
            AppLogger.log("设备绑定检查异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 查询服务器上已绑定的设备信息
     *
     * @param employeeId    员工ID（userId，如 GX0233）
     * @param authorization 认证头
     * @return 服务器保存的设备ID，未找到返回 null
     */
    private String queryDeviceInfo(String employeeId, String authorization) throws Exception {
        String url = CheckinConfig.DEVICE_BIND_GET_URL + employeeId;
        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", authorization)
                .header("User-Agent", AppConfig.USER_AGENT)
                .get()
                .build();

        String body = apiClient.signAndExecute(request);
        int code = parseBusinessCode(body);

        if (code == 401) {
            AppLogger.log("查询设备信息失败: Authorization 已过期，尝试自动登录...");
            if (authService.performLogin()) {
                authorization = settings.getAuthorization();
                Request retryRequest = new Request.Builder()
                        .url(url)
                        .header("Authorization", authorization)
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .get()
                        .build();
                body = apiClient.signAndExecute(retryRequest);
                code = parseBusinessCode(body);
            } else {
                AppLogger.log("自动登录失败，无法查询设备信息");
                return null;
            }
        }

        if (code != 200) {
            AppLogger.log("查询设备信息失败，code=" + code);
            return null;
        }

        return ApiClient.extractJsonField(body, "deviceInfo");
    }

    /**
     * 精确解析业务 code，支持任意数字 code
     */
    private int parseBusinessCode(String body) {
        if (body == null) return -1;
        String codeStr = ApiClient.extractJsonField(body, "code");
        if (codeStr != null) {
            try {
                return Integer.parseInt(codeStr);
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * 向服务器绑定当前设备信息
     *
     * @param deviceId      设备ID（webview.xxx 格式）
     * @param authorization 认证头
     * @return true-绑定成功；false-绑定失败
     */
    private boolean bindDevice(String deviceId, String authorization) throws Exception {
        String jsonBody = "{\"deviceInfo\":\"" + deviceId + "\"}";
        RequestBody requestBody = RequestBody.create(
                jsonBody, MediaType.parse("application/json;charset=utf-8"));

        Request request = new Request.Builder()
                .url(CheckinConfig.DEVICE_BIND_POST_URL)
                .header("Authorization", authorization)
                .header("Content-Type", "application/json;charset=utf-8")
                .header("User-Agent", AppConfig.USER_AGENT)
                .post(requestBody)
                .build();

        String body = apiClient.signAndExecute(request);
        int code = parseBusinessCode(body);

        if (code == 401) {
            AppLogger.log("绑定设备失败: Authorization 已过期，尝试自动登录...");
            if (authService.performLogin()) {
                authorization = settings.getAuthorization();
                RequestBody retryBody = RequestBody.create(
                        jsonBody, MediaType.parse("application/json;charset=utf-8"));
                Request retryRequest = new Request.Builder()
                        .url(CheckinConfig.DEVICE_BIND_POST_URL)
                        .header("Authorization", authorization)
                        .header("Content-Type", "application/json;charset=utf-8")
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .post(retryBody)
                        .build();
                body = apiClient.signAndExecute(retryRequest);
                code = parseBusinessCode(body);
            } else {
                AppLogger.log("自动登录失败，无法绑定设备");
                return false;
            }
        }

        if (code == 200) {
            AppLogger.log("设备绑定成功: " + deviceId);
            return true;
        } else {
            String msg = ApiClient.extractJsonField(body, "msg");
            AppLogger.log("设备绑定失败，code=" + code + (msg != null ? "，msg=" + msg : ""));
            return false;
        }
    }
}
