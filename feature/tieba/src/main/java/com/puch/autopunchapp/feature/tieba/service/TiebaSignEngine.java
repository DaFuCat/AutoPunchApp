package com.puch.autopunchapp.feature.tieba.service;

import com.puch.autopunchapp.feature.tieba.api.TiebaApiClient;
import com.puch.autopunchapp.feature.tieba.model.TiebaLike;
import com.puch.autopunchapp.feature.tieba.model.TiebaSignResult;
import com.puch.autopunchapp.feature.tieba.model.TiebaTbs;
import com.puch.autopunchapp.core.util.AppLogger;

import java.util.ArrayList;
import java.util.List;

public class TiebaSignEngine {
    private final TiebaApiClient apiClient;
    private final String cookie;
    private final String portrait;

    public TiebaSignEngine(String cookie, String portrait) {
        this.apiClient = new TiebaApiClient();
        this.cookie = cookie;
        this.portrait = portrait;
    }

    public List<SignRecord> signAll() {
        List<SignRecord> records = new ArrayList<>();
        try {
            List<TiebaLike> likes = fetchAllLikes();
            if (likes == null || likes.isEmpty()) {
                records.add(new SignRecord("未知", false, "没有关注的贴吧", 0, "", ""));
                return records;
            }

            for (TiebaLike like : likes) {
                TiebaTbs tbs = apiClient.fetchTbs(cookie);
                if (tbs == null || tbs.getTbs() == null || tbs.getTbs().isEmpty()) {
                    AppLogger.log(like.getForumName() + "【打卡失败】");
                    records.add(new SignRecord(like.getForumName(), false, "获取TBS失败", 0, "", ""));
                    continue;
                }
                TiebaSignResult result = apiClient.signForum(cookie, like.getForumId(), like.getForumName(), tbs.getTbs());
                SignRecord record = processResult(like.getForumName(), result);
                String status;
                if ("签到成功".equals(record.message)) {
                    status = "打卡成功";
                } else if ("今日已签到".equals(record.message)) {
                    status = "已签过到";
                } else {
                    status = "打卡失败";
                }
                AppLogger.log(record.forumName + "【" + status + "】");
                records.add(record);
            }
        } catch (Exception e) {
            records.add(new SignRecord("未知", false, "异常: " + e.getMessage(), 0, "", ""));
        }
        return records;
    }

    private List<TiebaLike> fetchAllLikes() throws Exception {
        List<TiebaLike> all = new ArrayList<>();
        int pageNum = 1;
        while (true) {
            List<TiebaLike> page = apiClient.fetchLikes(cookie, portrait, pageNum, 100);
            if (page == null || page.isEmpty()) break;
            all.addAll(page);
            if (page.size() < 100) break;
            pageNum++;
        }
        return all;
    }

    private SignRecord processResult(String forumName, TiebaSignResult result) {
        if (result == null) {
            return new SignRecord(forumName, false, "响应为空", 0, "", "");
        }
        if (result.isSignSuccessful()) {
            TiebaSignResult.UserInfo userInfo = result.getUserInfo();
            if (userInfo != null) {
                int bonus = parseIntSafe(userInfo.getSignBonusPoint());
                String levelName = userInfo.getLastLevelName();
                String currentLevel = userInfo.getLastLevel();
                return new SignRecord(forumName, true, "签到成功", bonus, levelName, currentLevel);
            }
            return new SignRecord(forumName, true, "签到成功", 0, "", "");
        } else if (result.isAlreadySigned()) {
            return new SignRecord(forumName, true, "今日已签到", 0, "", "");
        } else {
            return new SignRecord(forumName, false, result.getErrorCode(), 0, "", "");
        }
    }

    private int parseIntSafe(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 0;
        }
    }

    private int countSuccess(List<SignRecord> records) {
        int count = 0;
        for (SignRecord record : records) {
            if (record.success) count++;
        }
        return count;
    }

    public static class SignRecord {
        public final String forumName;
        public final boolean success;
        public final String message;
        public final int bonusPoints;
        public final String levelName;
        public final String currentLevel;

        public SignRecord(String forumName, boolean success, String message, int bonusPoints, String levelName, String currentLevel) {
            this.forumName = forumName;
            this.success = success;
            this.message = message;
            this.bonusPoints = bonusPoints;
            this.levelName = levelName;
            this.currentLevel = currentLevel;
        }
    }
}
