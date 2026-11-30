package com.puch.autopunchapp.checkin.service;

import com.puch.autopunchapp.common.config.AppConfig;
import com.puch.autopunchapp.common.network.ApiClient;
import com.puch.autopunchapp.util.AppLogger;
import com.puch.autopunchapp.util.AppSettings;
import com.puch.autopunchapp.util.VpnHelper;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import okhttp3.Request;

/**
 * 记录服务：负责查询打卡记录、判断是否已打卡
 * 单一职责：只处理与记录查询相关的逻辑
 */
public class RecordService {

    private final Context context;
    private final ApiClient apiClient;
    private final AppSettings settings;
    private final AuthService authService;

    public RecordService(Context context, ApiClient apiClient, AppSettings settings, AuthService authService) {
        this.context = context.getApplicationContext();
        this.apiClient = apiClient;
        this.settings = settings;
        this.authService = authService;
    }

    /**
     * 查询今日打卡记录
     */
    public List<CheckInRecord> fetchTodayRecords() {
        List<CheckInRecord> records = new ArrayList<>();
        if (!authService.ensureLoggedIn()) {
            return records;
        }
        try {
            JSONArray data = fetchRecordsRaw();
            String todayStr = DateUtil.today();

            for (int i = 0; i < data.length(); i++) {
                JSONObject record = data.getJSONObject(i);
                String punchStr = record.optString("punch", "");
                if (punchStr.isEmpty()) continue;

                java.time.LocalDateTime punchTime = parsePunchTime(punchStr);
                if (punchTime == null) continue;

                if (DateUtil.isSameDay(DateUtil.date(punchTime), DateUtil.parseDate(todayStr))) {
                    String location = record.optString("checkLocation", "");
                    boolean inRange = "1".equals(record.optString("punchRange", ""));
                    boolean commonDevice = "1".equals(record.optString("punchEqu", ""));
                    records.add(new CheckInRecord(punchStr, location, inRange, commonDevice));
                }
            }
        } catch (Exception e) {
            AppLogger.log("获取打卡记录异常: " + e.getMessage());
        }
        records.sort((a, b) -> a.punchTime.compareTo(b.punchTime));
        return records;
    }

    /**
     * 判断今日是否在指定时间段内已打卡
     */
    public boolean hasCheckedInToday(int startHour, int startMin, int endHour, int endMin) {
        String authorization = settings.getAuthorization();
        if (authorization.isEmpty()) {
            return false;
        }
        try {
            JSONArray data = fetchRecordsRaw();
            String todayStr = DateUtil.today();
            java.time.LocalDateTime start = LocalDateTimeUtil.parse(
                    todayStr + " " + String.format("%02d:%02d:00", startHour, startMin),
                    "yyyy-MM-dd HH:mm:ss");
            java.time.LocalDateTime end = LocalDateTimeUtil.parse(
                    todayStr + " " + String.format("%02d:%02d:00", endHour, endMin),
                    "yyyy-MM-dd HH:mm:ss");

            for (int i = 0; i < data.length(); i++) {
                JSONObject record = data.getJSONObject(i);
                String punchStr = record.optString("punch", "");
                if (punchStr.isEmpty()) continue;

                java.time.LocalDateTime punchTime = parsePunchTime(punchStr);
                if (punchTime == null) continue;

                if (DateUtil.isSameDay(DateUtil.date(punchTime), DateUtil.parseDate(todayStr))) {
                    if (DateUtil.isIn(DateUtil.date(punchTime), DateUtil.date(start), DateUtil.date(end))) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Exception e) {
            AppLogger.log("查询打卡记录异常: " + e.getMessage());
            return false;
        }
    }

    /**
     * 从最新打卡记录中提取设备ID
     * @return 设备ID，未找到则返回null
     */
    public String fetchLatestDeviceId() {
        if (!authService.ensureLoggedIn()) {
            return null;
        }
        try {
            JSONArray data = fetchRecordsRaw();
            if (data.length() == 0) {
                return null;
            }

            // 找到时间最新的一条记录
            JSONObject latestRecord = null;
            java.time.LocalDateTime latestTime = null;
            for (int i = 0; i < data.length(); i++) {
                JSONObject record = data.getJSONObject(i);
                String punchStr = record.optString("punch", "");
                if (punchStr.isEmpty()) continue;

                java.time.LocalDateTime punchTime = parsePunchTime(punchStr);
                if (punchTime == null) continue;

                if (latestTime == null || punchTime.isAfter(latestTime)) {
                    latestTime = punchTime;
                    latestRecord = record;
                }
            }

            if (latestRecord == null) {
                return null;
            }

            // 尝试多个可能的字段名
            String deviceId = latestRecord.optString("deviceId", "");
            if (deviceId.isEmpty()) {
                deviceId = latestRecord.optString("device_id", "");
            }
            if (deviceId.isEmpty()) {
                deviceId = latestRecord.optString("equipmentId", "");
            }
            if (deviceId.isEmpty()) {
                deviceId = latestRecord.optString("punchDeviceId", "");
            }

            if (!deviceId.isEmpty()) {
                AppLogger.log("从历史记录获取到设备ID: " + deviceId);
            }
            return deviceId.isEmpty() ? null : deviceId;
        } catch (Exception e) {
            AppLogger.log("获取设备ID异常: " + e.getMessage());
            return null;
        }
    }

    /**
     * 查询今日原始记录数据（JSONArray）
     */
    public JSONArray queryTodayRecords() {
        String authorization = settings.getAuthorization();
        if (authorization.isEmpty()) {
            AppLogger.log("Authorization 为空，无法查询打卡记录");
            return new JSONArray();
        }
        try {
            return fetchRecordsRaw();
        } catch (Exception e) {
            AppLogger.log("查询打卡记录异常: " + e.getMessage());
            return new JSONArray();
        }
    }

    private JSONArray fetchRecordsRaw() throws Exception {
        Request request = new Request.Builder()
                .url(AppConfig.CHECKIN_RECORDS_URL)
                .header("Authorization", settings.getAuthorization())
                .header("User-Agent", AppConfig.USER_AGENT)
                .get()
                .build();

        String body;
        try {
            body = apiClient.execute(request);
        } catch (Exception e) {
            if (VpnHelper.isNetworkConnectionError(e)) {
                VpnHelper.launchEasyConnect(context);
            }
            throw e;
        }
        int code = ApiClient.parseBusinessCode(body);

        if (code == 401) {
            AppLogger.log("查询打卡记录失败: Authorization 已过期，尝试自动登录...");
            if (authService.performLogin()) {
                AppLogger.log("自动登录成功，重新查询打卡记录");
                Request retryRequest = new Request.Builder()
                        .url(AppConfig.CHECKIN_RECORDS_URL)
                        .header("Authorization", settings.getAuthorization())
                        .header("User-Agent", AppConfig.USER_AGENT)
                        .get()
                        .build();
                body = apiClient.execute(retryRequest);
                code = ApiClient.parseBusinessCode(body);
            } else {
                AppLogger.log("自动登录失败，无法查询打卡记录");
                return new JSONArray();
            }
        }

        if (code != 200) {
            AppLogger.log("查询打卡记录失败，code=" + code);
            return new JSONArray();
        }

        JSONObject json = new JSONObject(body);
        if (!json.has("data")) {
            return new JSONArray();
        }
        return json.getJSONArray("data");
    }

    private java.time.LocalDateTime parsePunchTime(String punchStr) {
        String[] patterns = {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy/MM/dd HH:mm:ss",
                "yyyy/MM/dd HH:mm",
                "HH:mm:ss",
                "HH:mm"
        };
        for (String pattern : patterns) {
            try {
                if (pattern.startsWith("HH")) {
                    return LocalDateTimeUtil.parse(DateUtil.today() + " " + punchStr, "yyyy-MM-dd " + pattern);
                } else {
                    return LocalDateTimeUtil.parse(punchStr, pattern);
                }
            } catch (Exception e) {
                // try next
            }
        }
        return null;
    }

    public static class CheckInRecord {
        public String punchTime;
        public String location;
        public boolean inRange;
        public boolean commonDevice;

        public CheckInRecord(String punchTime, String location, boolean inRange, boolean commonDevice) {
            this.punchTime = punchTime;
            this.location = location;
            this.inRange = inRange;
            this.commonDevice = commonDevice;
        }
    }
}
