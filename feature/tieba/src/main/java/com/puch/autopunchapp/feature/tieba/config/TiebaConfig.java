package com.puch.autopunchapp.feature.tieba.config;

/**
 * 贴吧签到模块配置
 * 贴吧接口地址、密钥等常量统一维护于此
 */
public final class TiebaConfig {

    private TiebaConfig() {
    }

    // ==================== 贴吧接口地址 ====================
    public static final String LIKE_URL = "https://tieba.baidu.com/c/f/pc/myForumList";
    public static final String SIGN_URL = "https://tieba.baidu.com/c/c/forum/sign_pc";
    public static final String TBS_URL = "https://tieba.baidu.com/dc/common/tbs";

    // ==================== 签名密钥 ====================
    public static final String SIGN_KEY = "36770b1f34c9bbf2e7d1a99d2b82fa9e";
}
