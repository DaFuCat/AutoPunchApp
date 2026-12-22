package com.puch.autopunchapp.feature.bilibili.config;

import android.graphics.Color;

/**
 * B站助手模块常量集中管理
 * 所有魔法数值、任务名称、日志文本、UI参数统一维护于此
 */
public final class BilibiliConstants {

    private BilibiliConstants() {
    }

    // ==================== 任务名称 ====================
    public static final String TASK_NAME_DAILY = "每日经验";
    public static final String TASK_NAME_LIVE = "直播签到";
    public static final String TASK_NAME_MANGA = "漫画签到";
    public static final String TASK_NAME_VIP = "大会员权益";
    public static final String TASK_NAME_BIG_POINT = "大会员大积分";
    public static final String TASK_NAME_ALL = "B站助手一键任务";

    // ==================== 日志分隔线 ====================
    public static final String LOG_SEPARATOR_START = "================ B站助手开始执行 ================";
    public static final String LOG_SEPARATOR_END = "================ B站助手执行结束 ================";
    public static final String LOG_SEPARATOR_DAILY = "========== B站每日经验任务 ==========";
    public static final String LOG_SEPARATOR_LIVE = "========== B站直播任务 ==========";
    public static final String LOG_SEPARATOR_MANGA = "========== B站漫画任务 ==========";
    public static final String LOG_SEPARATOR_VIP = "========== B站大会员任务 ==========";
    public static final String LOG_SEPARATOR_BIG_POINT = "========== B站大会员大积分任务 ==========";

    // ==================== 每日经验任务数值 ====================
    public static final int DAILY_EXP_LOGIN = 5;              // 登录奖励经验
    public static final int DAILY_EXP_WATCH = 5;              // 观看视频经验
    public static final int DAILY_EXP_SHARE = 5;              // 分享视频经验
    public static final int DAILY_EXP_PER_COIN = 10;          // 每枚硬币经验
    public static final int DAILY_MAX_COIN_EXP = 50;          // 投币经验上限
    public static final int DAILY_MAX_COINS = 5;              // 每日最多投币数
    public static final int DAILY_TOTAL_EXP = 65;             // 每日经验总计
    public static final int DAILY_COIN_DELAY_MS = 1500;       // 投币间隔，防风控
    public static final int DAILY_WATCH_PLAYED_TIME = 30;     // 模拟观看秒数

    // ==================== 直播任务数值 ====================
    public static final int LIVE_SILVER2COIN_THRESHOLD = 700; // 银瓜子兑换硬币阈值

    // ==================== 大会员任务数值 ====================
    public static final int VIP_PRIVILEGE_CLAIM_END_DAY = 5;  // 月初权益领取截止日
    public static final int VIP_CHARGE_START_DAY = 25;        // 月底充电起始日
    public static final int VIP_CHARGE_ELEC_NUM = 50;         // 充电电量
    public static final int VIP_CHARGE_BP_NUM = 5;            // 使用B币数量

    // ==================== 大会员类型 ====================
    public static final int VIP_TYPE_NONE = 0;      // 非大会员
    public static final int VIP_TYPE_MONTHLY = 1;   // 月度大会员
    public static final int VIP_TYPE_YEARLY = 2;    // 年度大会员

    // ==================== 大会员权益类型 ====================
    public static final int VIP_PRIVILEGE_TYPE_B_COIN = 1;   // B币券
    public static final int VIP_PRIVILEGE_TYPE_BENEFIT = 2;  // 大会员福利
    public static final int VIP_VOUCHER_TYPE_EXPERIENCE = 9; // 大会员经验凭证

    // ==================== 大积分任务状态 ====================
    public static final int BIGPOINT_TASK_STATE_COMPLETED = 3; // 任务已完成

    // ==================== 通用日志文本 ====================
    public static final String LOG_COOKIE_MISSING = "Cookie未配置";
    public static final String LOG_COOKIE_MISSING_HINT = "请先前往 设置-B站助手设置-账号信息 配置Cookie";
    public static final String LOG_TODAY_COMPLETED = "今日已完成";
    public static final String LOG_ALREADY_SIGNED = "已签到，跳过";
    public static final String LOG_SUCCESS = "成功";
    public static final String LOG_FAILED = "失败";
    public static final String LOG_SKIPPED_DISABLED = "已跳过（未启用）";

    // ==================== B站 API 基础地址 ====================
    public static final String API_BASE = "https://api.bilibili.com";
    public static final String LIVE_API_BASE = "https://api.live.bilibili.com";
    public static final String MANGA_API_BASE = "https://manga.bilibili.com";

    // ==================== B站 API URL ====================
    public static final String DAILY_REWARD_URL = API_BASE + "/x/member/web/exp/reward";
    public static final String RANKING_URL = API_BASE + "/x/web-interface/ranking/v2?rid=0&type=all";
    public static final String COIN_ADD_URL = API_BASE + "/x/web-interface/coin/add";
    public static final String SHARE_ADD_URL = API_BASE + "/x/web-interface/share/add";
    public static final String HEARTBEAT_URL = API_BASE + "/x/click-interface/web/heartbeat";
    public static final String VIDEO_COINS_URL = API_BASE + "/x/web-interface/archive/coins";
    public static final String COIN_TODAY_EXP_URL = API_BASE + "/x/web-interface/coin/today/exp";
    public static final String NAV_URL = API_BASE + "/x/web-interface/nav";

    public static final String LIVE_SIGN_URL = LIVE_API_BASE + "/xlive/web-ucenter/v1/sign/DoSign";
    public static final String LIVE_WALLET_URL = LIVE_API_BASE + "/xlive/revenue/v1/wallet/getStatus";
    public static final String LIVE_SILVER2COIN_URL = LIVE_API_BASE + "/xlive/revenue/v1/wallet/silver2coin";

    public static final String MANGA_SIGN_URL = MANGA_API_BASE + "/twirp/activity.v1.Activity/ClockIn?platform=android";

    public static final String VIP_PRIVILEGE_URL = API_BASE + "/x/vip/privilege/receive";
    public static final String CHARGE_URL = API_BASE + "/x/ugcpay/web/v2/trade/elec/pay/quick";
    public static final String VIP_PRIVILEGE_MY_URL = API_BASE + "/x/vip/privilege/my";

    public static final String VIP_BIGPOINT_COMBINE_URL = API_BASE + "/x/vip_point/task/combine";
    public static final String VIP_BIGPOINT_SIGN2_URL = API_BASE + "/pgc/activity/score/task/sign2";
    public static final String VIP_BIGPOINT_RECEIVE_V2_URL = API_BASE + "/pgc/activity/score/task/receive/v2";
    public static final String VIP_BIGPOINT_COMPLETE_URL = API_BASE + "/pgc/activity/score/task/complete";
    public static final String VIP_BIGPOINT_COMPLETE_V2_URL = API_BASE + "/pgc/activity/score/task/complete/v2";
    public static final String VIP_BIGPOINT_VIEW_COMPLETE_URL = API_BASE + "/pgc/activity/deliver/task/complete";
    public static final String VIP_BIGPOINT_THREE_DAY_SIGN_URL = API_BASE + "/x/vip/vip_center/sign_in/three_days_sign";
    public static final String VIP_EXPERIENCE_ADD_URL = API_BASE + "/x/vip/experience/add";

    // 以下别名为兼容旧引用（AppConfig.BILIBILI_* → BilibiliConstants.BILIBILI_*）
    // 逐步迁移后可用简洁命名替代
    public static final String BILIBILI_API_BASE = API_BASE;
    public static final String BILIBILI_LIVE_API_BASE = LIVE_API_BASE;
    public static final String BILIBILI_MANGA_API_BASE = MANGA_API_BASE;
    public static final String BILIBILI_DAILY_REWARD_URL = DAILY_REWARD_URL;
    public static final String BILIBILI_RANKING_URL = RANKING_URL;
    public static final String BILIBILI_COIN_ADD_URL = COIN_ADD_URL;
    public static final String BILIBILI_SHARE_ADD_URL = SHARE_ADD_URL;
    public static final String BILIBILI_HEARTBEAT_URL = HEARTBEAT_URL;
    public static final String BILIBILI_VIDEO_COINS_URL = VIDEO_COINS_URL;
    public static final String BILIBILI_COIN_TODAY_EXP_URL = COIN_TODAY_EXP_URL;
    public static final String BILIBILI_NAV_URL = NAV_URL;
    public static final String BILIBILI_LIVE_SIGN_URL = LIVE_SIGN_URL;
    public static final String BILIBILI_LIVE_WALLET_URL = LIVE_WALLET_URL;
    public static final String BILIBILI_LIVE_SILVER2COIN_URL = LIVE_SILVER2COIN_URL;
    public static final String BILIBILI_MANGA_SIGN_URL = MANGA_SIGN_URL;
    public static final String BILIBILI_VIP_PRIVILEGE_URL = VIP_PRIVILEGE_URL;
    public static final String BILIBILI_CHARGE_URL = CHARGE_URL;
    public static final String BILIBILI_VIP_PRIVILEGE_MY_URL = VIP_PRIVILEGE_MY_URL;
    public static final String BILIBILI_VIP_BIGPOINT_COMBINE_URL = VIP_BIGPOINT_COMBINE_URL;
    public static final String BILIBILI_VIP_BIGPOINT_SIGN2_URL = VIP_BIGPOINT_SIGN2_URL;
    public static final String BILIBILI_VIP_BIGPOINT_RECEIVE_V2_URL = VIP_BIGPOINT_RECEIVE_V2_URL;
    public static final String BILIBILI_VIP_BIGPOINT_COMPLETE_URL = VIP_BIGPOINT_COMPLETE_URL;
    public static final String BILIBILI_VIP_BIGPOINT_COMPLETE_V2_URL = VIP_BIGPOINT_COMPLETE_V2_URL;
    public static final String BILIBILI_VIP_BIGPOINT_VIEW_COMPLETE_URL = VIP_BIGPOINT_VIEW_COMPLETE_URL;
    public static final String BILIBILI_VIP_BIGPOINT_THREE_DAY_SIGN_URL = VIP_BIGPOINT_THREE_DAY_SIGN_URL;
    public static final String BILIBILI_VIP_EXPERIENCE_ADD_URL = VIP_EXPERIENCE_ADD_URL;

    // ==================== Cookie 键名 ====================
    public static final String COOKIE_KEY_CSRF = "bili_jct";
    public static final String COOKIE_KEY_USER_ID = "DedeUserID";

    // ==================== JSON 通用字段 ====================
    public static final String JSON_CODE = "code";
    public static final String JSON_MESSAGE = "message";
    public static final String JSON_MSG = "msg";
    public static final String JSON_DATA = "data";
    public static final String JSON_LIST = "list";

    // ==================== JSON 每日任务字段 ====================
    public static final String JSON_LOGIN = "login";
    public static final String JSON_WATCH = "watch";
    public static final String JSON_COINS = "coins";
    public static final String JSON_SHARE = "share";

    // ==================== JSON 视频字段 ====================
    public static final String JSON_AID = "aid";
    public static final String JSON_BVID = "bvid";
    public static final String JSON_TITLE = "title";
    public static final String JSON_OWNER = "owner";
    public static final String JSON_MID = "mid";
    public static final String JSON_NAME = "name";

    // ==================== JSON 投币/直播字段 ====================
    public static final String JSON_MULTIPLY = "multiply";
    public static final String JSON_SILVER = "silver";
    public static final String JSON_COIN = "coin";
    public static final String JSON_SILVER_2_COIN_LEFT = "silver_2_coin_left";

    // ==================== JSON 用户字段 ====================
    public static final String JSON_UNAME = "uname";
    public static final String JSON_FACE = "face";
    public static final String JSON_LEVEL_INFO = "level_info";
    public static final String JSON_CURRENT_LEVEL = "current_level";
    public static final String JSON_CURRENT_EXP = "current_exp";
    public static final String JSON_NEXT_EXP = "next_exp";
    public static final String JSON_MONEY = "money";
    public static final String JSON_WALLET = "wallet";
    public static final String JSON_BCOIN_BALANCE = "bcoin_balance";
    public static final String JSON_VIP_STATUS = "vipStatus";

    // ==================== JSON 大会员字段 ====================
    public static final String JSON_VIP_TYPE = "vipType";
    public static final String JSON_TYPE = "type";
    public static final String JSON_STATE = "state";

    // ==================== JSON 大积分字段 ====================
    public static final String JSON_POINT_INFO = "point_info";
    public static final String JSON_POINT = "point";
    public static final String JSON_TASK_INFO = "task_info";
    public static final String JSON_TASK_INFO_ALT = "Task_info";
    public static final String JSON_MODULES = "modules";
    public static final String JSON_MODULES_ALT = "Modules";
    public static final String JSON_COMMON_TASK_ITEM = "common_task_item";
    public static final String JSON_TASK_CODE = "task_code";
    public static final String JSON_COMPLETE_TIMES = "complete_times";
    public static final String JSON_MAX_TIMES = "max_times";
    public static final String JSON_THREE_DAY_SIGN = "three_day_sign";
    public static final String JSON_SIGNED = "signed";

    // ==================== API 响应判断关键词 ====================
    private static final String MSG_ALREADY_SIGNED = "已签到";
    private static final String MSG_REPEAT = "重复";
    private static final String MSG_REPEAT_EN = "repeat";
    private static final String MSG_ALREADY_RECEIVED = "已领取";
    private static final String MSG_ALREADY_EXISTS = "已存在";
    private static final String MSG_ALREADY_COMPLETED = "已完成";
    private static final String MSG_ALREADY_EXCHANGED = "已兑换";
    private static final String MSG_INSUFFICIENT = "不足";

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
     * 判断接口返回消息是否表示"已领取"
     */
    public static boolean isAlreadyReceived(String msg) {
        return msg.contains(MSG_ALREADY_RECEIVED)
                || msg.contains(MSG_REPEAT)
                || msg.contains(MSG_ALREADY_EXISTS);
    }

    /**
     * 判断接口返回消息是否表示"已完成/已处理"
     */
    public static boolean isAlreadyCompleted(String msg) {
        return msg.contains(MSG_ALREADY_COMPLETED)
                || msg.contains(MSG_ALREADY_RECEIVED)
                || msg.contains(MSG_ALREADY_EXCHANGED);
    }

    /**
     * 判断接口返回消息是否表示"资源不足"
     */
    public static boolean isInsufficient(String msg) {
        return msg.contains(MSG_INSUFFICIENT);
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
