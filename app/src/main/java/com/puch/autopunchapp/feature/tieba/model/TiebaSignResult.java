package com.puch.autopunchapp.feature.tieba.model;

public class TiebaSignResult {
    private String errorCode;
    private UserInfo userInfo;

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public UserInfo getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserInfo userInfo) {
        this.userInfo = userInfo;
    }

    public boolean isSignSuccessful() {
        return "0".equals(errorCode);
    }

    public boolean isAlreadySigned() {
        return errorCode != null && errorCode.contains("已经签过");
    }

    public static class UserInfo {
        private String userId;
        private String isSignIn;
        private String userSignRank;
        private String signTime;
        private String contSignNum;
        private String totalSignNum;
        private String signBonusPoint;
        private String missSignNum;
        private String levelName;
        private String levelupScore;
        private String lastLevelScore;
        private String lastScoreLeft;
        private String lastLevelName;
        private String lastLevel;
        private String memberStatus;

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public String getIsSignIn() {
            return isSignIn;
        }

        public void setIsSignIn(String isSignIn) {
            this.isSignIn = isSignIn;
        }

        public String getUserSignRank() {
            return userSignRank;
        }

        public void setUserSignRank(String userSignRank) {
            this.userSignRank = userSignRank;
        }

        public String getSignTime() {
            return signTime;
        }

        public void setSignTime(String signTime) {
            this.signTime = signTime;
        }

        public String getContSignNum() {
            return contSignNum;
        }

        public void setContSignNum(String contSignNum) {
            this.contSignNum = contSignNum;
        }

        public String getTotalSignNum() {
            return totalSignNum;
        }

        public void setTotalSignNum(String totalSignNum) {
            this.totalSignNum = totalSignNum;
        }

        public String getSignBonusPoint() {
            return signBonusPoint;
        }

        public void setSignBonusPoint(String signBonusPoint) {
            this.signBonusPoint = signBonusPoint;
        }

        public String getMissSignNum() {
            return missSignNum;
        }

        public void setMissSignNum(String missSignNum) {
            this.missSignNum = missSignNum;
        }

        public String getLevelName() {
            return levelName;
        }

        public void setLevelName(String levelName) {
            this.levelName = levelName;
        }

        public String getLevelupScore() {
            return levelupScore;
        }

        public void setLevelupScore(String levelupScore) {
            this.levelupScore = levelupScore;
        }

        public String getLastLevelScore() {
            return lastLevelScore;
        }

        public void setLastLevelScore(String lastLevelScore) {
            this.lastLevelScore = lastLevelScore;
        }

        public String getLastScoreLeft() {
            return lastScoreLeft;
        }

        public void setLastScoreLeft(String lastScoreLeft) {
            this.lastScoreLeft = lastScoreLeft;
        }

        public String getLastLevelName() {
            return lastLevelName;
        }

        public void setLastLevelName(String lastLevelName) {
            this.lastLevelName = lastLevelName;
        }

        public String getLastLevel() {
            return lastLevel;
        }

        public void setLastLevel(String lastLevel) {
            this.lastLevel = lastLevel;
        }

        public String getMemberStatus() {
            return memberStatus;
        }

        public void setMemberStatus(String memberStatus) {
            this.memberStatus = memberStatus;
        }
    }
}
