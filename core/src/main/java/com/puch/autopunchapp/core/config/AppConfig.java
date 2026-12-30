package com.puch.autopunchapp.core.config;

/**
 * 应用配置集中管理
 * 所有 URL、常量、默认值统一维护于此
 */
public final class AppConfig {

    private AppConfig() {
    }

    // ==================== 自动更新配置 ====================
    public static final String RELEASES_API_URL = "https://gitee.com/api/v5/repos/jayli22/autopunchapp/releases?per_page=100";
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

}
