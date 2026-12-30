package com.puch.autopunchapp.feature.checkin.service;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.feature.checkin.config.CheckinConfig;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.model.CheckInAddress;
import com.puch.autopunchapp.feature.checkin.util.CheckInSettings;
import com.puch.autopunchapp.feature.checkin.util.MakeUpPolicy;
import com.puch.autopunchapp.feature.checkin.util.VpnHelper;

import android.content.Context;

import java.time.LocalDate;
import java.util.Random;

import okhttp3.Request;

/**
 * 打卡服务：负责上班/下班打卡核心逻辑
 * 单一职责：只处理打卡请求的发送和重试
 */
public class CheckInService {

    private final Context context;
    private final ApiClient apiClient;
    private final AppSettings settings;
    private final AuthService authService;
    private final DeviceBindService deviceBindService;
    private final RecordService recordService;
    private final CheckInSettings checkInSettings;
    private final Random random;

    public CheckInService(Context context, ApiClient apiClient, AppSettings settings,
                          AuthService authService, DeviceBindService deviceBindService) {
        this.context = context.getApplicationContext();
        this.apiClient = apiClient;
        this.settings = settings;
        this.authService = authService;
        this.deviceBindService = deviceBindService;
        this.recordService = new RecordService(this.context, apiClient, settings, authService);
        this.checkInSettings = new CheckInSettings(this.context);
        this.random = new Random();
    }

    /**
     * 执行打卡（通用）
     *
     * @param label 日志标签，如"上班"、"下班"
     * @return 是否成功
     */
    public TaskRunReport doCheckIn(String label) {
        String url = buildCheckInUrl();
        AppLogger.log(label + "打卡坐标: " + url);

        int attempt = 0;
        String authorization = settings.getAuthorization();
        boolean easyConnectLaunched = false;
        String failureReason = label + "打卡失败，请查看运行日志";

        if (!authorization.isEmpty()) {
            deviceBindService.ensureDeviceBound();
        }

        while (attempt < CheckinConfig.MAX_RETRIES) {
            attempt++;
            if (authorization.isEmpty()) {
                AppLogger.log("Authorization 为空，跳过" + label + "打卡");
                return TaskRunReport.failed(label + "打卡失败：登录状态为空");
            }

            try {
                Request request = new Request.Builder()
                        .url(url)
                        .header("Authorization", authorization)
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .get()
                        .build();

                String body = apiClient.signAndExecute(request);
                int code = ApiClient.parseBusinessCode(body);

                if (code == 401) {
                    AppLogger.log(label + "打卡失败: Authorization 已过期，尝试自动登录...");
                    if (authService.performLogin()) {
                        authorization = settings.getAuthorization();
                        AppLogger.log("自动登录成功，重新尝试" + label + "打卡");
                        continue;
                    } else {
                        AppLogger.log("自动登录失败，跳过本次" + label + "打卡");
                        return TaskRunReport.failed(label + "打卡失败：登录已过期且自动登录失败");
                    }
                } else if (code == 200) {
                    AppLogger.log(label + "打卡成功");
                    return TaskRunReport.success(label + "打卡成功");
                } else {
                    failureReason = label + "打卡失败，服务返回 code=" + code;
                    AppLogger.log(label + "打卡失败，code=" + code + "，返回：" + body + "，第" + attempt + "次尝试");
                }
            } catch (Exception e) {
                String detail = e.getMessage();
                if (detail == null || detail.trim().isEmpty()) {
                    detail = e.getClass().getSimpleName();
                }
                failureReason = label + "打卡失败：" + detail;
                AppLogger.log(label + "打卡失败: " + e.getMessage() + "，第" + attempt + "次尝试");
                if (!easyConnectLaunched && VpnHelper.isNetworkConnectionError(e)) {
                    easyConnectLaunched = true;
                    VpnHelper.launchEasyConnect(context);
                }
            }

            if (attempt < CheckinConfig.MAX_RETRIES) {
                AppLogger.log(label + "打卡将在 3 秒后重试...");
                try {
                    Thread.sleep(CheckinConfig.RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return TaskRunReport.failed(label + "打卡被中断");
                }
            }
        }
        AppLogger.log(label + "打卡重试次数已用完，放弃");
        return TaskRunReport.failed(failureReason + "（已重试" + CheckinConfig.MAX_RETRIES + "次）");
    }

    /**
     * 上班打卡
     */
    public TaskRunReport doMorningCheckIn() {
        AppLogger.log("执行上班打卡");
        if (isWeekend()) {
            AppLogger.log("今天是周末，跳过上班打卡");
            return TaskRunReport.skipped("今天是周末，无需上班打卡");
        }
        if (!authService.ensureLoggedIn()) {
            AppLogger.log("登录失败，无法执行上班打卡");
            return TaskRunReport.failed("登录失败，请检查账号信息、网络或企业 VPN");
        }
        return doCheckIn("上班");
    }

    /**
     * 下班打卡
     */
    public TaskRunReport doEveningCheckIn() {
        AppLogger.log("执行下班打卡");
        if (isWeekend()) {
            AppLogger.log("今天是周末，跳过下班打卡");
            return TaskRunReport.skipped("今天是周末，无需下班打卡");
        }
        if (!authService.ensureLoggedIn()) {
            AppLogger.log("登录失败，无法执行下班打卡");
            return TaskRunReport.failed("登录失败，请检查账号信息、网络或企业 VPN");
        }
        TaskRunReport report = doCheckIn("下班");
        if (report.isSuccessful()) {
            markEveningCompleted();
        }
        return report;
    }

    /**
     * 下班补卡检查。
     *
     * <p>只有工作日、开启下班打卡、本地没有完成记录、并且考勤接口确认今日没有下班记录时才补卡。
     * 查询失败时跳过本次，等待下一个整点闹钟再次检查，避免误判导致重复打卡。</p>
     */
    public TaskRunReport doEveningMakeUpCheck(int hour) {
        AppLogger.log("执行 " + hour + " 点下班补卡检查");
        LocalDate today = LocalDate.now();
        boolean completedToday = today.toString().equals(checkInSettings.getLastEveningCheckDate());
        MakeUpPolicy.Decision precheck = MakeUpPolicy.precheck(
                today.getDayOfWeek(), settings.isEnableEvening(), completedToday);
        if (precheck != MakeUpPolicy.Decision.NEEDS_QUERY) {
            logMakeUpSkip(precheck);
            return TaskRunReport.skipped(makeUpSkipSummary(precheck));
        }

        if (!authService.ensureLoggedIn()) {
            AppLogger.log("登录失败，无法执行补卡");
            return TaskRunReport.failed("登录失败，无法执行补卡");
        }

        MakeUpPolicy.Decision decision = MakeUpPolicy.afterQuery(recordService.hasEveningCheckInToday());
        switch (decision) {
            case SKIP_QUERY_FAILED:
                AppLogger.log("无法确认今日是否已有下班打卡记录，为避免重复打卡，本次补卡跳过");
                return TaskRunReport.failed("无法确认今日是否已有下班打卡记录，已跳过补卡");
            case SKIP_ALREADY_CHECKED_IN:
                AppLogger.log("今日已有下班打卡记录，跳过补卡");
                checkInSettings.setLastEveningCheckDate(today.toString());
                return TaskRunReport.skipped("今日已有下班打卡记录，无需补卡");
            case EXECUTE:
                TaskRunReport report = doCheckIn("下班补卡");
                if (report.isSuccessful()) {
                    markEveningCompleted();
                }
                return report;
            default:
                AppLogger.log("当前状态无需补卡: " + decision);
                return TaskRunReport.skipped("当前状态无需补卡");
        }
    }

    /**
     * 手动打卡（统一入口）
     */
    public boolean performManualCheckIn(boolean isMorning) {
        if (!authService.ensureLoggedIn()) {
            return false;
        }
        String label = isMorning ? "上班" : "下班";
        TaskRunReport report = doCheckIn(label);
        boolean success = report.isSuccessful();
        if (success && !isMorning) {
            markEveningCompleted();
        }
        return success;
    }

    /**
     * 手动上班打卡
     */
    public void doManualMorningCheckIn() {
        if (!authService.ensureLoggedIn()) {
            AppLogger.log("登录失败，无法手动上班打卡");
            return;
        }
        doCheckIn("手动上班");
    }

    /**
     * 手动下班打卡
     */
    public void doManualEveningCheckIn() {
        if (!authService.ensureLoggedIn()) {
            AppLogger.log("登录失败，无法手动下班打卡");
            return;
        }
        if (doCheckIn("手动下班").isSuccessful()) {
            markEveningCompleted();
        }
    }

    private void markEveningCompleted() {
        checkInSettings.setLastEveningCheckDate(LocalDate.now().toString());
    }

    private void logMakeUpSkip(MakeUpPolicy.Decision decision) {
        switch (decision) {
            case SKIP_DISABLED:
                AppLogger.log("已关闭下班打卡，跳过补卡");
                break;
            case SKIP_WEEKEND:
                AppLogger.log("今天是周末，跳过下班补卡");
                break;
            case SKIP_LOCAL_SUCCESS:
                AppLogger.log("今日已完成下班打卡，跳过补卡");
                break;
            default:
                AppLogger.log("当前状态无需补卡: " + decision);
                break;
        }
    }

    private String makeUpSkipSummary(MakeUpPolicy.Decision decision) {
        switch (decision) {
            case SKIP_DISABLED:
                return "已关闭下班打卡，无需补卡";
            case SKIP_WEEKEND:
                return "今天是周末，无需补卡";
            case SKIP_LOCAL_SUCCESS:
                return "今日已完成下班打卡，无需补卡";
            default:
                return "当前状态无需补卡";
        }
    }

    private String buildCheckInUrl() {
        CheckInAddress selected = checkInSettings.getSelectedAddress();

        double baseLng, baseLat;
        String addr;

        if (selected != null) {
            baseLng = selected.longitude;
            baseLat = selected.latitude;
            addr = selected.address;
        } else {
            String configuredLng = settings.getCheckinBaseLng();
            String configuredLat = settings.getCheckinBaseLat();
            String configuredAddr = settings.getCheckinAddress();
            try {
                baseLng = !configuredLng.isEmpty() ? Double.parseDouble(configuredLng) : CheckinConfig.BASE_LNG;
            } catch (NumberFormatException e) {
                baseLng = CheckinConfig.BASE_LNG;
            }
            try {
                baseLat = !configuredLat.isEmpty() ? Double.parseDouble(configuredLat) : CheckinConfig.BASE_LAT;
            } catch (NumberFormatException e) {
                baseLat = CheckinConfig.BASE_LAT;
            }
            addr = !configuredAddr.isEmpty() ? configuredAddr : CheckinConfig.ADDRESS;
        }

        double angle = random.nextDouble() * 2 * Math.PI;
        double distanceMeters = random.nextDouble() * 10;
        double latOffset = distanceMeters * Math.cos(angle) / 111000.0;
        double lngOffset = distanceMeters * Math.sin(angle) / (111000.0 * Math.cos(Math.toRadians(baseLat)));
        double lng = baseLng + lngOffset;
        double lat = baseLat + latOffset;
        return String.format(java.util.Locale.US,
                "%s?lng=%.15f&lat=%.15f&addr=%s&deviceId=%s",
                CheckinConfig.ENDPOINT, lng, lat, addr, settings.getDeviceId());
    }

    private boolean isWeekend() {
        return java.time.LocalDateTime.now().getDayOfWeek().getValue() > 5;
    }
}
