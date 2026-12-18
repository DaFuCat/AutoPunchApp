package com.puch.autopunchapp.core.config;

/**
 * 应用配置集中管理
 * 所有 URL、常量、默认值统一维护于此
 */
public final class AppConfig {

    private AppConfig() {
    }

    // ==================== 打卡系统配置 ====================
    public static final String CHECKIN_BASE_URL = "https://bpms.crhms.cn/prod-api";
    public static final String CHECKIN_ENDPOINT = CHECKIN_BASE_URL + "/hrms/hxzkHrEmployeeCheck/checkOnNew";
    public static final String CHECKIN_RECORDS_URL = CHECKIN_BASE_URL + "/hrms/hxzkHrEmployeeCheck/myList";
    public static final String DEVICE_BIND_GET_URL = CHECKIN_BASE_URL + "/hrms/sUserKaoqin/";
    public static final String DEVICE_BIND_POST_URL = CHECKIN_BASE_URL + "/hrms/sUserKaoqin";
    public static final String LOGIN_CAPTCHA_URL = CHECKIN_BASE_URL + "/captchaImage";
    public static final String LOGIN_URL = CHECKIN_BASE_URL + "/login";
    public static final String USER_INFO_URL = CHECKIN_BASE_URL + "/getInfo";

    public static final double CHECKIN_BASE_LNG = 112.933733;
    public static final double CHECKIN_BASE_LAT = 28.221462;
    public static final String CHECKIN_ADDRESS = "湖南省长沙市岳麓区金星中路469号湖南省药品监督管理局";
    public static final String CHECKIN_DEVICE_ID = "";

    // ==================== 贴吧签到配置 ====================
    public static final String TIEBA_LIKE_URL = "https://tieba.baidu.com/c/f/pc/myForumList";
    public static final String TIEBA_SIGN_URL = "https://tieba.baidu.com/c/c/forum/sign_pc";
    public static final String TIEBA_TBS_URL = "https://tieba.baidu.com/dc/common/tbs";
    public static final String TIEBA_SIGN_KEY = "36770b1f34c9bbf2e7d1a99d2b82fa9e";

    // ==================== B站助手配置 ====================
    public static final String BILIBILI_API_BASE = "https://api.bilibili.com";
    public static final String BILIBILI_LIVE_API_BASE = "https://api.live.bilibili.com";
    public static final String BILIBILI_MANGA_API_BASE = "https://manga.bilibili.com";

    public static final String BILIBILI_DAILY_REWARD_URL = BILIBILI_API_BASE + "/x/member/web/exp/reward";
    public static final String BILIBILI_RANKING_URL = BILIBILI_API_BASE + "/x/web-interface/ranking/v2?rid=0&type=all";
    public static final String BILIBILI_COIN_ADD_URL = BILIBILI_API_BASE + "/x/web-interface/coin/add";
    public static final String BILIBILI_SHARE_ADD_URL = BILIBILI_API_BASE + "/x/web-interface/share/add";
    public static final String BILIBILI_HEARTBEAT_URL = BILIBILI_API_BASE + "/x/click-interface/web/heartbeat";
    public static final String BILIBILI_VIDEO_COINS_URL = BILIBILI_API_BASE + "/x/web-interface/archive/coins";
    public static final String BILIBILI_NAV_URL = BILIBILI_API_BASE + "/x/web-interface/nav";

    public static final String BILIBILI_LIVE_SIGN_URL = BILIBILI_LIVE_API_BASE + "/xlive/web-ucenter/v1/sign/DoSign";
    public static final String BILIBILI_LIVE_WALLET_URL = BILIBILI_LIVE_API_BASE + "/xlive/revenue/v1/wallet/getStatus";
    public static final String BILIBILI_LIVE_SILVER2COIN_URL = BILIBILI_LIVE_API_BASE + "/xlive/revenue/v1/wallet/silver2coin";

    public static final String BILIBILI_MANGA_SIGN_URL = BILIBILI_MANGA_API_BASE + "/twirp/activity.v1.Activity/ClockIn?platform=android";

    public static final String BILIBILI_VIP_PRIVILEGE_URL = BILIBILI_API_BASE + "/x/vip/privilege/receive";
    public static final String BILIBILI_CHARGE_URL = BILIBILI_API_BASE + "/x/ugcpay/web/v2/trade/elec/pay/quick";
    public static final String BILIBILI_VIP_PRIVILEGE_MY_URL = BILIBILI_API_BASE + "/x/vip/privilege/my";

    // 大会员大积分
    public static final String BILIBILI_VIP_BIGPOINT_COMBINE_URL = BILIBILI_API_BASE + "/x/vip_point/task/combine";
    public static final String BILIBILI_VIP_BIGPOINT_SIGN2_URL = BILIBILI_API_BASE + "/pgc/activity/score/task/sign2";
    public static final String BILIBILI_VIP_BIGPOINT_RECEIVE_V2_URL = BILIBILI_API_BASE + "/pgc/activity/score/task/receive/v2";
    public static final String BILIBILI_VIP_BIGPOINT_COMPLETE_URL = BILIBILI_API_BASE + "/pgc/activity/score/task/complete";
    public static final String BILIBILI_VIP_BIGPOINT_COMPLETE_V2_URL = BILIBILI_API_BASE + "/pgc/activity/score/task/complete/v2";
    public static final String BILIBILI_VIP_BIGPOINT_VIEW_COMPLETE_URL = BILIBILI_API_BASE + "/pgc/activity/deliver/task/complete";
    public static final String BILIBILI_VIP_BIGPOINT_THREE_DAY_SIGN_URL = BILIBILI_API_BASE + "/x/vip/vip_center/sign_in/three_days_sign";
    public static final String BILIBILI_VIP_EXPERIENCE_ADD_URL = BILIBILI_API_BASE + "/x/vip/experience/add";

    // ==================== 自动更新配置 ====================
    public static final String UPDATE_API_URL = "https://gitee.com/api/v5/repos/jayli22/autopunchapp/releases/latest";
    public static final String GITEE_RELEASE_DOWNLOAD_BASE = "https://gitee.com/jayli22/autopunchapp/releases/download/";

    // ==================== 百度 OCR 配置 ====================
    public static final String BAIDU_OCR_TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token";
    public static final String BAIDU_OCR_RECOGNIZE_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/general_basic";

    // ==================== HTTP 通用配置 ====================
    /**
     * 模拟官方APP（蓝信内 uni-app WebView）的 User-Agent
     * 使用移动端 WebView 特征，避免被服务器识别为桌面浏览器
     */
    public static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 13; SM-G9810 Build/TP1A.220624.014; wv) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.0.0 Mobile Safari/537.36 "
            + "uni-app Html5Plus/1.0";
    public static final int HTTP_CONNECT_TIMEOUT_SECONDS = 15;
    public static final int HTTP_READ_TIMEOUT_SECONDS = 15;

    // ==================== 打卡重试配置 ====================
    public static final int CHECKIN_MAX_RETRIES = 10;
    public static final int CHECKIN_RETRY_DELAY_MS = 3000;
    public static final int LOGIN_MAX_CAPTCHA_RETRIES = 10;
    public static final int LOGIN_CAPTCHA_RETRY_DELAY_MS = 2000;
}
