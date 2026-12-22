package com.puch.autopunchapp.feature.bilibili.model;

/**
 * B站用户个人信息
 */
public class UserInfo {

    public String uname = "";
    public String face = "";
    public int level = 0;
    public int currentExp = 0;
    public int nextExp = 0;
    public int coins = 0;
    public double bcoin = 0;
    public int vipType = 0;    // 0=非会员, 1=月度, 2=年度
    public int vipStatus = 0;  // 0=过期/无效, 1=有效
    public int bigPoint = 0;   // 大会员大积分

    public boolean isVip() {
        return vipStatus == 1 && vipType > 0;
    }

    public String getVipText() {
        if (!isVip()) return "非大会员";
        return vipType == 2 ? "年度大会员" : "月度大会员";
    }

    public int getExpProgress() {
        if (nextExp <= 0) return 100;
        return Math.min(100, (int) ((currentExp * 100.0) / nextExp));
    }
}
