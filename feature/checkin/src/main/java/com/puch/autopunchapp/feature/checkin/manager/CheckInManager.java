package com.puch.autopunchapp.feature.checkin.manager;

import com.puch.autopunchapp.feature.checkin.service.AuthService;
import com.puch.autopunchapp.feature.checkin.service.CheckInService;
import com.puch.autopunchapp.feature.checkin.service.DeviceBindService;
import com.puch.autopunchapp.feature.checkin.service.KeepAliveService;
import com.puch.autopunchapp.feature.checkin.service.RecordService;
import com.puch.autopunchapp.feature.checkin.model.CheckInRecord;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.core.util.AppSettings;

import org.json.JSONArray;

import java.util.List;

/**
 * 打卡管理器（Facade 模式）
 * 作为外观类统一暴露打卡相关接口，内部委托给各个单一职责服务
 * 保留原有接口不变，确保上层调用方无需修改
 */
public class CheckInManager {

    private final AuthService authService;
    private final DeviceBindService deviceBindService;
    private final CheckInService checkInService;
    private final KeepAliveService keepAliveService;
    private final RecordService recordService;

    public CheckInManager(android.content.Context context) {
        AppSettings settings = new AppSettings(context);
        ApiClient apiClient = new ApiClient();
        this.authService = new AuthService(context, apiClient, settings);
        this.deviceBindService = new DeviceBindService(apiClient, settings, authService);
        this.checkInService = new CheckInService(context, apiClient, settings, authService, deviceBindService);
        this.keepAliveService = new KeepAliveService(context, apiClient, settings, authService);
        this.recordService = new RecordService(context, apiClient, settings, authService);
    }

    // ==================== 鉴权 ====================
    public boolean performLogin() {
        return authService.performLogin();
    }

    // ==================== 打卡 ====================
    public TaskRunReport doMorningCheckIn() {
        return checkInService.doMorningCheckIn();
    }

    public TaskRunReport doEveningCheckIn() {
        return checkInService.doEveningCheckIn();
    }

    public TaskRunReport doEveningMakeUpCheck(int hour) {
        return checkInService.doEveningMakeUpCheck(hour);
    }

    public boolean doCheckIn(String baseUrl, String label) {
        return checkInService.doCheckIn(label).isSuccessful();
    }

    public boolean performManualCheckIn(boolean isMorning) {
        return checkInService.performManualCheckIn(isMorning);
    }

    public void doManualMorningCheckIn() {
        checkInService.doManualMorningCheckIn();
    }

    public void doManualEveningCheckIn() {
        checkInService.doManualEveningCheckIn();
    }

    // ==================== 保活 ====================
    public void keepAlive() {
        keepAliveService.keepAlive();
    }

    // ==================== 记录查询 ====================
    public List<CheckInRecord> fetchTodayRecords() {
        return recordService.fetchTodayRecords();
    }

    public JSONArray queryTodayRecords() {
        return recordService.queryTodayRecords();
    }

}
