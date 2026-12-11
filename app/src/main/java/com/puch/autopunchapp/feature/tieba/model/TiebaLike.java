package com.puch.autopunchapp.feature.tieba.model;

public class TiebaLike {
    private String forumId;
    private String forumName;
    private String avatar;
    private String levelId;
    private String hotNum;
    private String role;
    private String isOfficialForum;

    public String getForumId() {
        return forumId;
    }

    public void setForumId(String forumId) {
        this.forumId = forumId;
    }

    public String getForumName() {
        return forumName;
    }

    public void setForumName(String forumName) {
        this.forumName = forumName;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getLevelId() {
        return levelId;
    }

    public void setLevelId(String levelId) {
        this.levelId = levelId;
    }

    public String getHotNum() {
        return hotNum;
    }

    public void setHotNum(String hotNum) {
        this.hotNum = hotNum;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getIsOfficialForum() {
        return isOfficialForum;
    }

    public void setIsOfficialForum(String isOfficialForum) {
        this.isOfficialForum = isOfficialForum;
    }
}
