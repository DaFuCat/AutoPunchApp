package com.puch.autopunchapp.feature.heybox.model;

/**
 * 小黑盒用户信息模型
 */
public class HeyboxUserInfo {

    public String username;
    public String avatar;
    public int level;
    public int exp;
    public int maxExp;
    public int hCoin;
    public int continuousDays;

    public HeyboxUserInfo() {
    }

    public HeyboxUserInfo(String username, String avatar, int level, int exp, int maxExp, int hCoin, int continuousDays) {
        this.username = username;
        this.avatar = avatar;
        this.level = level;
        this.exp = exp;
        this.maxExp = maxExp;
        this.hCoin = hCoin;
        this.continuousDays = continuousDays;
    }
}
