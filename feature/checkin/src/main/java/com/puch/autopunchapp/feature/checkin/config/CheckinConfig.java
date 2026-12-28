package com.puch.autopunchapp.feature.checkin.config;

/**
 * 打卡模块配置
 * 打卡系统 URL、坐标、重试策略等常量统一维护于此
 */
public final class CheckinConfig {

    private CheckinConfig() {
    }

    // ==================== 打卡接口地址 ====================
    public static final String BASE_URL = "https://bpms.crhms.cn/prod-api";
    public static final String ENDPOINT = BASE_URL + "/hrms/hxzkHrEmployeeCheck/checkOnNew";
    public static final String RECORDS_URL = BASE_URL + "/hrms/hxzkHrEmployeeCheck/myList";
    public static final String DEVICE_BIND_GET_URL = BASE_URL + "/hrms/sUserKaoqin/";
    public static final String DEVICE_BIND_POST_URL = BASE_URL + "/hrms/sUserKaoqin";
    public static final String LOGIN_CAPTCHA_URL = BASE_URL + "/captchaImage";
    public static final String LOGIN_URL = BASE_URL + "/login";
    public static final String USER_INFO_URL = BASE_URL + "/getInfo";

    // ==================== 默认打卡坐标与地址 ====================
    public static final double BASE_LNG = 112.933733;
    public static final double BASE_LAT = 28.221462;
    public static final String ADDRESS = "湖南省长沙市岳麓区金星中路469号湖南省药品监督管理局";

    // ==================== 重试策略 ====================
    public static final int MAX_RETRIES = 10;
    public static final int RETRY_DELAY_MS = 3000;
    public static final int MAX_CAPTCHA_RETRIES = 10;
    public static final int CAPTCHA_RETRY_DELAY_MS = 2000;

    // ==================== 晚间补卡判定 ====================
    /**
     * 中午 12 点及之后的打卡记录视为下班打卡（与手动打卡的上午/下午划分一致）。
     */
    public static final int EVENING_RECORD_START_HOUR = 12;
}
