package com.puch.autopunchapp.feature.tieba.api;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.feature.tieba.config.TiebaConfig;
import com.puch.autopunchapp.feature.tieba.model.TiebaLike;
import com.puch.autopunchapp.feature.tieba.model.TiebaSignResult;
import com.puch.autopunchapp.feature.tieba.model.TiebaTbs;
import com.puch.autopunchapp.core.util.AppLogger;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class TiebaApiClient {
    private static final MediaType FORM_TYPE = MediaType.parse("application/x-www-form-urlencoded;charset=utf-8");

    private final OkHttpClient client;

    public TiebaApiClient() {
        this.client = new OkHttpClient();
    }

    public List<TiebaLike> fetchLikes(String cookie, String portrait, int pageNum, int pageSize) throws Exception {
        String bodyStr = TiebaRequestBuilder.buildLikeParams(portrait, String.valueOf(pageNum), String.valueOf(pageSize));
        String responseStr = post(TiebaConfig.LIKE_URL, cookie, bodyStr);
        return parseLikeResponse(responseStr);
    }

    public TiebaTbs fetchTbs(String cookie) throws Exception {
        String bodyStr = TiebaRequestBuilder.buildTbsParams();
        String responseStr = post(TiebaConfig.TBS_URL, cookie, bodyStr);
        return parseTbsResponse(responseStr);
    }

    public TiebaSignResult signForum(String cookie, String fid, String kw, String tbs) throws Exception {
        String bodyStr = TiebaRequestBuilder.buildSignParams(fid, kw, tbs);
        String responseStr = post(TiebaConfig.SIGN_URL, cookie, bodyStr);
        return parseSignResponse(responseStr);
    }

    private String post(String url, String cookie, String body) throws IOException {
        RequestBody requestBody = RequestBody.create(body, FORM_TYPE);
        Request request = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("User-Agent", AppConfig.USER_AGENT)
                .post(requestBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private List<TiebaLike> parseLikeResponse(String response) {
        List<TiebaLike> likes = new ArrayList<>();
        try {
            JSONObject json = new JSONObject(response);
            String errorCode = json.optString("error_code");
            if (!"0".equals(errorCode)) {
                AppLogger.log("获取关注列表失败, error_code=" + errorCode);
                return likes;
            }
            JSONObject data = json.optJSONObject("data");
            if (data == null) return likes;
            JSONArray likeArray = data.optJSONArray("like");
            if (likeArray == null) return likes;
            for (int i = 0; i < likeArray.length(); i++) {
                JSONObject item = likeArray.optJSONObject(i);
                if (item == null) continue;
                TiebaLike like = new TiebaLike();
                like.setForumId(item.optString("forum_id"));
                like.setForumName(item.optString("forum_name"));
                like.setAvatar(item.optString("avatar"));
                like.setLevelId(item.optString("level_id"));
                like.setHotNum(item.optString("level_name"));
                like.setRole(item.optString("role"));
                like.setIsOfficialForum(item.optString("is_official_forum"));
                likes.add(like);
            }
        } catch (JSONException e) {
            AppLogger.log("解析关注列表失败: " + e.getMessage());
        }
        return likes;
    }

    private TiebaTbs parseTbsResponse(String response) {
        TiebaTbs tbs = new TiebaTbs();
        try {
            JSONObject json = new JSONObject(response);
            tbs.setTbs(json.optString("tbs"));
            tbs.setIsLogin(json.optString("is_login"));
        } catch (JSONException e) {
            AppLogger.log("解析TBS失败: " + e.getMessage());
        }
        return tbs;
    }

    private TiebaSignResult parseSignResponse(String response) {
        TiebaSignResult result = new TiebaSignResult();
        try {
            JSONObject json = new JSONObject(response);
            if (json.has("error_msg")) {
                String errorMsg = json.optString("error_msg");
                result.setErrorCode(errorMsg);
                return result;
            }
            result.setErrorCode(json.optString("error_code"));
            JSONObject userInfoJson = json.optJSONObject("user_info");
            if (userInfoJson != null) {
                TiebaSignResult.UserInfo userInfo = new TiebaSignResult.UserInfo();
                userInfo.setUserId(userInfoJson.optString("user_id"));
                userInfo.setIsSignIn(userInfoJson.optString("is_sign_in"));
                userInfo.setUserSignRank(userInfoJson.optString("user_sign_rank"));
                userInfo.setSignTime(userInfoJson.optString("sign_time"));
                userInfo.setContSignNum(userInfoJson.optString("cont_sign_num"));
                userInfo.setTotalSignNum(userInfoJson.optString("total_sign_num"));
                userInfo.setSignBonusPoint(userInfoJson.optString("sign_bonus_point"));
                userInfo.setMissSignNum(userInfoJson.optString("miss_sign_num"));
                userInfo.setLevelName(userInfoJson.optString("level_name"));
                userInfo.setLevelupScore(userInfoJson.optString("levelup_score"));
                userInfo.setLastLevelScore(userInfoJson.optString("last_level_score"));
                userInfo.setLastScoreLeft(userInfoJson.optString("last_score_left"));
                userInfo.setLastLevelName(userInfoJson.optString("last_level_name"));
                userInfo.setLastLevel(userInfoJson.optString("last_level"));
                userInfo.setMemberStatus(userInfoJson.optString("member_status"));
                result.setUserInfo(userInfo);
            }
        } catch (JSONException e) {
            AppLogger.log("解析签到响应失败: " + e.getMessage());
            result.setErrorCode("解析失败");
        }
        return result;
    }
}
