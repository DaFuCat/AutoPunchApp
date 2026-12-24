package com.puch.autopunchapp.feature.heybox.config;

import android.graphics.Color;

/**
 * 小黑盒模块常量集中管理
 * 所有魔法数值、任务名称、日志文本、UI参数统一维护于此
 */
public final class HeyboxConstants {

    private HeyboxConstants() {
    }

    // ==================== 任务名称 ====================
    public static final String TASK_NAME_SIGN = "每日签到";
    public static final String TASK_NAME_SHARE_POST = "分享帖子";
    public static final String TASK_NAME_SHARE_GAME = "分享游戏";
    public static final String TASK_NAME_SHARE_REVIEW = "分享评价";
    public static final String TASK_NAME_ALL = "小黑盒一键任务";

    // ==================== 日志分隔线 ====================
    public static final String LOG_SEPARATOR_START = "================ 小黑盒开始执行 ================";
    public static final String LOG_SEPARATOR_END = "================ 小黑盒执行结束 ================";
    public static final String LOG_SEPARATOR_SIGN = "========== 小黑盒签到任务 ==========";
    public static final String LOG_SEPARATOR_SHARE = "========== 小黑盒分享任务 ==========";

    // ==================== 通用日志文本 ====================
    public static final String LOG_COOKIE_MISSING = "Cookie未配置";
    public static final String LOG_COOKIE_MISSING_HINT = "请先前往 设置-小黑盒设置-账号信息 配置Cookie";
    public static final String LOG_TODAY_COMPLETED = "今日已完成";
    public static final String LOG_ALREADY_SIGNED = "已签到，跳过";
    public static final String LOG_SUCCESS = "成功";
    public static final String LOG_FAILED = "失败";
    public static final String LOG_SKIPPED_DISABLED = "已跳过（未启用）";

    // ==================== 小黑盒 API 基础地址 ====================
    public static final String API_BASE = "https://api.xiaoheihe.cn";

    // ==================== 小黑盒 API URL ====================
    public static final String SIGN_URL = API_BASE + "/task/sign";
    public static final String TASK_LIST_URL = API_BASE + "/task/list";
    public static final String SHARE_EVENT_URL = API_BASE + "/task/share_event";
    public static final String USER_INFO_URL = API_BASE + "/user/info";

    // ==================== Cookie 键名 ====================
    public static final String COOKIE_KEY_PKEY = "pkey";
    public static final String COOKIE_KEY_TOKEN = "x_xhh_tokenid";

    // ==================== JSON 通用字段 ====================
    public static final String JSON_CODE = "code";
    public static final String JSON_MESSAGE = "message";
    public static final String JSON_MSG = "msg";
    public static final String JSON_DATA = "data";
    public static final String JSON_LIST = "list";

    // ==================== JSON 用户字段 ====================
    public static final String JSON_USERNAME = "username";
    public static final String JSON_AVATAR = "avatar";
    public static final String JSON_LEVEL = "level";
    public static final String JSON_EXP = "exp";
    public static final String JSON_HEYBOX_COIN = "h_coin";
    public static final String JSON_CONTINUOUS_DAYS = "continuous_days";

    // ==================== JSON 任务字段 ====================
    public static final String JSON_TASK_ID = "task_id";
    public static final String JSON_TASK_NAME = "task_name";
    public static final String JSON_TASK_STATUS = "status";
    public static final String JSON_COMPLETED = "completed";

    // ==================== API 响应判断关键词 ====================
    private static final String MSG_ALREADY_SIGNED = "已签到";
    private static final String MSG_REPEAT = "重复";
    private static final String MSG_REPEAT_EN = "repeat";
    private static final String MSG_ALREADY_RECEIVED = "已领取";
    private static final String MSG_ALREADY_EXISTS = "已存在";
    private static final String MSG_ALREADY_COMPLETED = "已完成";

    // ==================== 通用工具方法 ====================

    /**
     * 从 Cookie 字符串中提取指定键的值
     */
    public static String extractCookieValue(String cookie, String key) {
        if (cookie == null || cookie.isEmpty()) return "";
        String[] parts = cookie.split(";");
        String prefix = key + "=";
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith(prefix)) {
                return trimmed.substring(prefix.length());
            }
        }
        return "";
    }

    /**
     * 判断接口返回消息是否表示"已签到/已执行过"
     */
    public static boolean isAlreadySigned(String msg) {
        return msg.contains(MSG_ALREADY_SIGNED)
                || msg.contains(MSG_REPEAT)
                || msg.contains(MSG_REPEAT_EN);
    }

    /**
     * 判断接口返回消息是否表示"已领取/已完成"
     */
    public static boolean isAlreadyCompleted(String msg) {
        return msg.contains(MSG_ALREADY_COMPLETED)
                || msg.contains(MSG_ALREADY_RECEIVED)
                || msg.contains(MSG_ALREADY_EXISTS);
    }

    // ==================== 结果表格颜色 ====================
    public static final int COLOR_HEADER_BG = Color.parseColor("#E8F0FE");
    public static final int COLOR_HEADER_TEXT = Color.parseColor("#2E5AAC");
    public static final int COLOR_ROW_TEXT = Color.parseColor("#333333");
    public static final int COLOR_STATUS_SUCCESS = Color.parseColor("#4CAF50");
    public static final int COLOR_STATUS_FAILURE = Color.parseColor("#E53935");
    public static final int COLOR_MESSAGE_TEXT = Color.parseColor("#666666");
    public static final int COLOR_DIVIDER = Color.parseColor("#EEEEEE");

    // ==================== 结果表格文字大小 ====================
    public static final float TEXT_SIZE_HEADER = 13f;
    public static final float TEXT_SIZE_ROW = 13f;
    public static final float TEXT_SIZE_EMPTY = 14f;

    // ==================== 结果表格间距 ====================
    public static final int PADDING_ROW_VERTICAL = 10;
    public static final int PADDING_ROW_HORIZONTAL = 8;
    public static final int PADDING_EMPTY_VERTICAL = 8;

    // ==================== 结果表格列权重 ====================
    public static final float WEIGHT_COLUMN_NAME = 2f;
    public static final float WEIGHT_COLUMN_STATUS = 1f;
    public static final float WEIGHT_COLUMN_MESSAGE = 1f;

    // ==================== 结果表格分隔线 ====================
    public static final int DIVIDER_HEIGHT = 1;

    // ==================== 结果表格文本 ====================
    public static final String TABLE_HEADER_NAME = "任务名称";
    public static final String TABLE_HEADER_STATUS = "状态";
    public static final String TABLE_HEADER_MESSAGE = "结果";
    public static final String TABLE_STATUS_SUCCESS = "成功";
    public static final String TABLE_STATUS_FAILURE = "失败";
    public static final String TABLE_EMPTY_MESSAGE = "暂无任务记录";
}
