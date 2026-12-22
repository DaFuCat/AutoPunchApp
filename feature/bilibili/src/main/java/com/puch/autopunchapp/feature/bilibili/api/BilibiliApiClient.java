package com.puch.autopunchapp.feature.bilibili.api;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.DailyRewardInfo;
import com.puch.autopunchapp.feature.bilibili.model.UserInfo;
import com.puch.autopunchapp.feature.bilibili.model.VideoInfo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * B站API客户端
 * 封装所有B站接口调用
 */
public class BilibiliApiClient {

    private final OkHttpClient client;

    public BilibiliApiClient() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(AppConfig.HTTP_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(AppConfig.HTTP_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
    }

    // ==================== 通用请求方法 ====================

    private String get(String url, String cookie) throws IOException {
        return get(url, cookie, "https://www.bilibili.com");
    }

    private String get(String url, String cookie, String referer) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("User-Agent", AppConfig.USER_AGENT)
                .header("Referer", referer)
                .get()
                .build();
        try (Response response = client.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private String post(String url, String cookie, FormBody body) throws IOException {
        return post(url, cookie, body, "https://www.bilibili.com");
    }

    private String post(String url, String cookie, FormBody body, String referer) throws IOException {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("User-Agent", AppConfig.USER_AGENT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .post(body);
        if (referer != null && !referer.isEmpty()) {
            builder.header("Referer", referer);
        }
        try (Response response = client.newCall(builder.build()).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private String postJson(String url, String cookie, String jsonBody, String referer) throws IOException {
        okhttp3.RequestBody body = okhttp3.RequestBody.create(
                jsonBody, okhttp3.MediaType.parse("application/json"));
        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("User-Agent", AppConfig.USER_AGENT)
                .header("Content-Type", "application/json")
                .post(body);
        if (referer != null && !referer.isEmpty()) {
            builder.header("Referer", referer);
        }
        try (Response response = client.newCall(builder.build()).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private String postLive(String url, String cookie, FormBody body) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("User-Agent", AppConfig.USER_AGENT)
                .header("Referer", "https://link.bilibili.com")
                .header("Origin", "https://link.bilibili.com")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .post(body)
                .build();
        try (Response response = client.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private String postManga(String url, String cookie) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .header("Cookie", cookie)
                .header("User-Agent", AppConfig.USER_AGENT)
                .header("Origin", "https://manga.bilibili.com")
                .header("Host", "manga.bilibili.com")
                .header("Content-Type", "application/json")
                .post(okhttp3.RequestBody.create("{}", okhttp3.MediaType.parse("application/json")))
                .build();
        try (Response response = client.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    private int parseCode(String response) {
        try {
            JSONObject json = new JSONObject(response);
            return json.optInt(BilibiliConstants.JSON_CODE, -1);
        } catch (JSONException e) {
            return -1;
        }
    }

    private String parseMessage(String response) {
        try {
            JSONObject json = new JSONObject(response);
            return json.optString(BilibiliConstants.JSON_MESSAGE, json.optString(BilibiliConstants.JSON_MSG, "未知错误"));
        } catch (JSONException e) {
            return "解析失败";
        }
    }

    private JSONObject parseData(String response) {
        try {
            JSONObject json = new JSONObject(response);
            return json.optJSONObject(BilibiliConstants.JSON_DATA);
        } catch (JSONException e) {
            return null;
        }
    }

    private String extractCsrf(String cookie) {
        return BilibiliConstants.extractCookieValue(cookie, BilibiliConstants.COOKIE_KEY_CSRF);
    }

    // ==================== 每日任务接口 ====================

    /**
     * 获取每日任务经验奖励信息
     */
    public DailyRewardInfo getDailyRewardInfo(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_DAILY_REWARD_URL, cookie);
        DailyRewardInfo info = new DailyRewardInfo();
        try {
            JSONObject data = parseData(response);
            if (data != null) {
                info.login = data.optBoolean(BilibiliConstants.JSON_LOGIN, false);
                info.watch = data.optBoolean(BilibiliConstants.JSON_WATCH, false);
                info.coins = data.optInt(BilibiliConstants.JSON_COINS, 0) >= BilibiliConstants.DAILY_MAX_COIN_EXP;
                info.share = data.optBoolean(BilibiliConstants.JSON_SHARE, false);
                info.coinsCount = data.optInt(BilibiliConstants.JSON_COINS, 0);
            }
        } catch (Exception e) {
            AppLogger.log("解析每日任务信息失败: " + e.getMessage());
        }
        return info;
    }

    /**
     * 获取今日通过投币已获得的经验值
     */
    public int getTodayCoinExp(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_COIN_TODAY_EXP_URL, cookie);
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                return json.optInt(BilibiliConstants.JSON_DATA, 0);
            }
        } catch (JSONException e) {
            AppLogger.log("解析投币经验失败: " + e.getMessage());
        }
        return 0;
    }

    /**
     * 获取排行榜视频列表
     */
    public List<VideoInfo> getRankingVideos(String cookie) throws IOException {
        List<VideoInfo> videos = new ArrayList<>();
        String response = get(BilibiliConstants.BILIBILI_RANKING_URL, cookie);
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) != 0) return videos;
            JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
            if (data == null) return videos;
            JSONArray list = data.optJSONArray(BilibiliConstants.JSON_LIST);
            if (list == null) return videos;
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.optJSONObject(i);
                if (item == null) continue;
                long aid = item.optLong(BilibiliConstants.JSON_AID, 0);
                String bvid = item.optString(BilibiliConstants.JSON_BVID, "");
                String title = item.optString(BilibiliConstants.JSON_TITLE, "");
                JSONObject owner = item.optJSONObject(BilibiliConstants.JSON_OWNER);
                long ownerId = owner != null ? owner.optLong(BilibiliConstants.JSON_MID, 0) : 0;
                String ownerName = owner != null ? owner.optString(BilibiliConstants.JSON_NAME, "") : "";
                if (aid > 0 && !bvid.isEmpty()) {
                    videos.add(new VideoInfo(aid, bvid, title, ownerId, ownerName));
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析排行榜视频失败: " + e.getMessage());
        }
        return videos;
    }

    /**
     * 查询当前用户对视频的投币状态
     */
    public boolean hasCoined(String cookie, long aid) throws IOException {
        String url = BilibiliConstants.BILIBILI_VIDEO_COINS_URL + "?aid=" + aid;
        String response = get(url, cookie);
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    return data.optInt(BilibiliConstants.JSON_MULTIPLY, 0) > 0;
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析投币状态失败: " + e.getMessage());
        }
        return false;
    }

    /**
     * 为视频投币
     */
    public boolean addCoin(String cookie, long aid, String bvid, int multiply, boolean selectLike) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("aid", String.valueOf(aid))
                .add("multiply", String.valueOf(multiply))
                .add("select_like", selectLike ? "1" : "0")
                .add("cross_domain", "true")
                .add("csrf", csrf)
                .build();
        // 投币接口需要视频页面的 Referer，否则容易被风控
        String videoReferer = "https://www.bilibili.com/video/" + bvid + "/";
        String response = post(BilibiliConstants.BILIBILI_COIN_ADD_URL, cookie, body, videoReferer);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        AppLogger.log("投币失败: " + parseMessage(response));
        return false;
    }

    /**
     * 分享视频
     */
    public boolean shareVideo(String cookie, long aid) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("aid", String.valueOf(aid))
                .add("csrf", csrf)
                .build();
        // 分享接口不要加 Referer，BiliBiliToolPro 中只设置了 Origin
        String response = post(BilibiliConstants.BILIBILI_SHARE_ADD_URL, cookie, body, null);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        // 分享过了也认为是成功
        if (BilibiliConstants.isAlreadySigned(msg)) {
            return true;
        }
        AppLogger.log("分享视频失败: " + msg);
        return false;
    }

    /**
     * 上报视频观看心跳（模拟观看）
     */
    public boolean uploadHeartbeat(String cookie, long aid, int playedTime) throws IOException {
        String csrf = extractCsrf(cookie);
        long nowSec = System.currentTimeMillis() / 1000;
        String url = BilibiliConstants.BILIBILI_HEARTBEAT_URL + "?aid=" + aid + "&played_time=" + playedTime;
        FormBody body = new FormBody.Builder()
                .add("csrf", csrf)
                .add("start_ts", String.valueOf(nowSec))
                .add("played_time", String.valueOf(playedTime))
                .add("type", "3")
                .add("dt", "2")
                .add("jsonp", "jsonp")
                .add("sid", "0")
                .add("epid", "0")
                .build();
        String response = post(url, cookie, body);
        int code = parseCode(response);
        return code == 0;
    }

    /**
     * 访问导航接口，确认登录状态（触发每日登录奖励）
     */
    public boolean nav(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_NAV_URL, cookie);
        int code = parseCode(response);
        return code == 0;
    }

    /**
     * 获取用户大会员类型
     * @return 0=非会员, 1=月度大会员, 2=年度大会员
     */
    public int getVipType(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_NAV_URL, cookie);
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    return data.optInt(BilibiliConstants.JSON_VIP_TYPE, 0);
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析大会员状态失败: " + e.getMessage());
        }
        return 0;
    }

    /**
     * 获取用户个人信息（导航接口）
     */
    public UserInfo getUserInfo(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_NAV_URL, cookie);
        UserInfo info = new UserInfo();
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    info.uname = data.optString(BilibiliConstants.JSON_UNAME, "");
                    info.face = data.optString(BilibiliConstants.JSON_FACE, "");
                    info.vipType = data.optInt(BilibiliConstants.JSON_VIP_TYPE, 0);
                    info.vipStatus = data.optInt(BilibiliConstants.JSON_VIP_STATUS, 0);
                    info.coins = data.optInt(BilibiliConstants.JSON_MONEY, 0);

                    JSONObject levelInfo = data.optJSONObject(BilibiliConstants.JSON_LEVEL_INFO);
                    if (levelInfo != null) {
                        info.level = levelInfo.optInt(BilibiliConstants.JSON_CURRENT_LEVEL, 0);
                        info.currentExp = levelInfo.optInt(BilibiliConstants.JSON_CURRENT_EXP, 0);
                        info.nextExp = levelInfo.optInt(BilibiliConstants.JSON_NEXT_EXP, 0);
                    }

                    JSONObject wallet = data.optJSONObject(BilibiliConstants.JSON_WALLET);
                    if (wallet != null) {
                        info.bcoin = wallet.optDouble(BilibiliConstants.JSON_BCOIN_BALANCE, 0);
                    }
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析用户信息失败: " + e.getMessage());
        }
        return info;
    }

    // ==================== 直播接口 ====================

    /**
     * 直播签到
     */
    public boolean liveSign(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_LIVE_SIGN_URL, cookie, "https://link.bilibili.com");
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadySigned(msg)) {
            return true;
        }
        AppLogger.log("直播签到失败: " + msg);
        return false;
    }

    /**
     * 获取直播钱包状态（银瓜子、硬币、今日兑换次数）
     */
    public LiveWalletStatus getLiveWalletStatus(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_LIVE_WALLET_URL, cookie, "https://link.bilibili.com");
        LiveWalletStatus status = new LiveWalletStatus();
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    status.silver = data.optInt(BilibiliConstants.JSON_SILVER, 0);
                    status.coin = data.optInt(BilibiliConstants.JSON_COIN, 0);
                    status.silver2coinLeft = data.optInt(BilibiliConstants.JSON_SILVER_2_COIN_LEFT, 0);
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析直播钱包失败: " + e.getMessage());
        }
        return status;
    }

    /**
     * 银瓜子兑换硬币
     */
    public boolean silver2coin(String cookie) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("csrf", csrf)
                .add("csrf_token", csrf)
                .build();
        String response = postLive(BilibiliConstants.BILIBILI_LIVE_SILVER2COIN_URL, cookie, body);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyCompleted(msg) || BilibiliConstants.isInsufficient(msg)) {
            AppLogger.log("银瓜子兑换: " + msg);
            return false;
        }
        AppLogger.log("银瓜子兑换失败: " + msg);
        return false;
    }

    // ==================== 漫画接口 ====================

    /**
     * 漫画签到
     */
    public boolean mangaSign(String cookie) throws IOException {
        String response = postManga(BilibiliConstants.BILIBILI_MANGA_SIGN_URL, cookie);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadySigned(msg)) {
            return true;
        }
        AppLogger.log("漫画签到失败: " + msg);
        return false;
    }

    // ==================== 大会员接口 ====================

    /**
     * 领取大会员权益
     * type: 1=B币券, 2=大会员福利
     */
    public boolean receiveVipPrivilege(String cookie, int type) throws IOException {
        String csrf = extractCsrf(cookie);
        String url = BilibiliConstants.BILIBILI_VIP_PRIVILEGE_URL + "?type=" + type + "&csrf=" + csrf;
        FormBody body = new FormBody.Builder()
                .add("type", String.valueOf(type))
                .add("csrf", csrf)
                .build();
        String response = post(url, cookie, body);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyReceived(msg)) {
            return true;
        }
        AppLogger.log("领取大会员权益失败: " + msg);
        return false;
    }

    /**
     * 大会员充电（使用B币券）
     */
    public boolean charge(String cookie, String upMid, int elecNum, int bpNum) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("elec_num", String.valueOf(elecNum))
                .add("up_mid", upMid)
                .add("otype", "up")
                .add("oid", upMid)
                .add("csrf", csrf)
                .add("bp_num", String.valueOf(bpNum))
                .build();
        String response = post(BilibiliConstants.BILIBILI_CHARGE_URL, cookie, body);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        AppLogger.log("充电失败: " + parseMessage(response));
        return false;
    }

    /**
     * 获取我的大会员权益信息（B币券状态）
     */
    public VipPrivilegeInfo getVipPrivilegeMy(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_VIP_PRIVILEGE_MY_URL, cookie);
        VipPrivilegeInfo info = new VipPrivilegeInfo();
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    JSONArray list = data.optJSONArray(BilibiliConstants.JSON_LIST);
                    if (list != null) {
                        for (int i = 0; i < list.length(); i++) {
                            JSONObject item = list.optJSONObject(i);
                            if (item == null) continue;
                            int type = item.optInt(BilibiliConstants.JSON_TYPE, 0);
                            int state = item.optInt(BilibiliConstants.JSON_STATE, 0);
                            if (type == BilibiliConstants.VIP_PRIVILEGE_TYPE_B_COIN) {
                                info.bCoinCouponState = state;
                            }
                        }
                    }
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析大会员权益失败: " + e.getMessage());
        }
        return info;
    }

    // ==================== 大会员大积分接口 ====================

    private static final String BIGPOINT_REFERER_TASK = "https://big.bilibili.com/mobile/bigPoint/task";
    private static final String BIGPOINT_REFERER_INDEX = "https://big.bilibili.com/mobile/index";

    /**
     * 获取大会员大积分中心信息（任务列表、积分、签到状态）
     */
    public VipBigPointCombine getVipBigPointCombine(String cookie) throws IOException {
        String csrf = extractCsrf(cookie);
        String url = BilibiliConstants.BILIBILI_VIP_BIGPOINT_COMBINE_URL + "?csrf=" + csrf;
        String response = get(url, cookie, BIGPOINT_REFERER_TASK);
        VipBigPointCombine combine = new VipBigPointCombine();
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    // 解析积分信息
                    JSONObject pointInfo = data.optJSONObject(BilibiliConstants.JSON_POINT_INFO);
                    if (pointInfo != null) {
                        combine.currentPoints = pointInfo.optInt(BilibiliConstants.JSON_POINT, 0);
                    }
                    // 解析任务列表（分模块结构）
                    JSONObject taskInfo = data.optJSONObject(BilibiliConstants.JSON_TASK_INFO_ALT);
                    if (taskInfo == null) {
                        taskInfo = data.optJSONObject(BilibiliConstants.JSON_TASK_INFO);
                    }
                    if (taskInfo != null) {
                        JSONArray modules = taskInfo.optJSONArray(BilibiliConstants.JSON_MODULES_ALT);
                        if (modules == null) {
                            modules = taskInfo.optJSONArray(BilibiliConstants.JSON_MODULES);
                        }
                        if (modules != null) {
                            for (int m = 0; m < modules.length(); m++) {
                                JSONObject module = modules.optJSONObject(m);
                                if (module == null) continue;
                                JSONArray taskItems = module.optJSONArray(BilibiliConstants.JSON_COMMON_TASK_ITEM);
                                if (taskItems == null) continue;
                                for (int i = 0; i < taskItems.length(); i++) {
                                    JSONObject item = taskItems.optJSONObject(i);
                                    if (item == null) continue;
                                    VipBigPointTask task = new VipBigPointTask();
                                    task.taskCode = item.optString(BilibiliConstants.JSON_TASK_CODE, "");
                                    task.state = item.optInt(BilibiliConstants.JSON_STATE, 0);
                                    task.title = item.optString(BilibiliConstants.JSON_TITLE, "");
                                    task.completeTimes = item.optInt(BilibiliConstants.JSON_COMPLETE_TIMES, 0);
                                    task.maxTimes = item.optInt(BilibiliConstants.JSON_MAX_TIMES, 0);
                                    combine.tasks.add(task);
                                }
                            }
                        }
                    }
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析大会员大积分信息失败: " + e.getMessage());
        }
        return combine;
    }

    /**
     * 获取大会员3日签到信息
     */
    public boolean getVipBigPointThreeDaySign(String cookie) throws IOException {
        String csrf = extractCsrf(cookie);
        String url = BilibiliConstants.BILIBILI_VIP_BIGPOINT_THREE_DAY_SIGN_URL + "?csrf=" + csrf;
        String response = get(url, cookie, BIGPOINT_REFERER_TASK);
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    JSONObject sign = data.optJSONObject(BilibiliConstants.JSON_THREE_DAY_SIGN);
                    if (sign != null) {
                        return sign.optBoolean(BilibiliConstants.JSON_SIGNED, false);
                    }
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析大会员签到信息失败: " + e.getMessage());
        }
        return false;
    }

    /**
     * 大会员大积分签到（新版 sign2）
     */
    public boolean vipBigPointSign(String cookie) throws IOException {
        String csrf = extractCsrf(cookie);
        String url = BilibiliConstants.BILIBILI_VIP_BIGPOINT_SIGN2_URL + "?csrf=" + csrf;
        String response = postJson(url, cookie, "{}", BIGPOINT_REFERER_INDEX);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadySigned(msg)) {
            return true;
        }
        AppLogger.log("大会员大积分签到失败: " + msg);
        return false;
    }

    /**
     * 领取大会员大积分任务（v2）
     */
    public boolean receiveVipBigPointTask(String cookie, String taskCode) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("task_code", taskCode)
                .add("csrf", csrf)
                .build();
        String response = post(BilibiliConstants.BILIBILI_VIP_BIGPOINT_RECEIVE_V2_URL, cookie, body, BIGPOINT_REFERER_TASK);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyReceived(msg)) {
            return true;
        }
        AppLogger.log("领取大积分任务[" + taskCode + "]失败: " + msg);
        return false;
    }

    /**
     * 完成大会员大积分任务（普通版，bonus/privilege 使用）
     */
    public boolean completeVipBigPointTask(String cookie, String taskCode) throws IOException {
        String response = postJson(
                BilibiliConstants.BILIBILI_VIP_BIGPOINT_COMPLETE_URL,
                cookie,
                "{\"taskCode\":\"" + taskCode + "\"}",
                BIGPOINT_REFERER_TASK);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyCompleted(msg)) {
            return true;
        }
        AppLogger.log("完成大积分任务[" + taskCode + "]失败: " + msg);
        return false;
    }

    /**
     * 完成大会员大积分任务（V2版，dress-view/ogvwatchnew 使用）
     */
    public boolean completeVipBigPointTaskV2(String cookie, String taskCode) throws IOException {
        FormBody body = new FormBody.Builder()
                .add("TaskCode", taskCode)
                .build();
        String response = post(BilibiliConstants.BILIBILI_VIP_BIGPOINT_COMPLETE_V2_URL, cookie, body, BIGPOINT_REFERER_TASK);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyCompleted(msg)) {
            return true;
        }
        AppLogger.log("完成大积分任务V2[" + taskCode + "]失败: " + msg);
        return false;
    }

    /**
     * 完成浏览页面任务（animatetab/filmtab 使用）
     */
    public boolean completeVipBigPointView(String cookie, String channel) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("channel", channel)
                .add("csrf", csrf)
                .build();
        String response = post(BilibiliConstants.BILIBILI_VIP_BIGPOINT_VIEW_COMPLETE_URL, cookie, body, BIGPOINT_REFERER_TASK);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyCompleted(msg)) {
            return true;
        }
        AppLogger.log("完成大积分浏览任务[" + channel + "]失败: " + msg);
        return false;
    }

    /**
     * 获取大会员凭证信息（用于判断经验任务状态）
     */
    public VouchersInfo getVouchersInfo(String cookie) throws IOException {
        String response = get(BilibiliConstants.BILIBILI_VIP_PRIVILEGE_MY_URL, cookie, BIGPOINT_REFERER_TASK);
        VouchersInfo info = new VouchersInfo();
        try {
            JSONObject json = new JSONObject(response);
            if (json.optInt(BilibiliConstants.JSON_CODE, -1) == 0) {
                JSONObject data = json.optJSONObject(BilibiliConstants.JSON_DATA);
                if (data != null) {
                    JSONArray list = data.optJSONArray(BilibiliConstants.JSON_LIST);
                    if (list != null) {
                        for (int i = 0; i < list.length(); i++) {
                            JSONObject item = list.optJSONObject(i);
                            if (item == null) continue;
                            int type = item.optInt(BilibiliConstants.JSON_TYPE, 0);
                            if (type == BilibiliConstants.VIP_VOUCHER_TYPE_EXPERIENCE) { // 大会员经验
                                info.state = item.optInt(BilibiliConstants.JSON_STATE, -1);
                                break;
                            }
                        }
                    }
                }
            }
        } catch (JSONException e) {
            AppLogger.log("解析大会员凭证信息失败: " + e.getMessage());
        }
        return info;
    }

    /**
     * 兑换大会员经验（专属等级加速包）
     */
    public boolean obtainVipExperience(String cookie) throws IOException {
        String csrf = extractCsrf(cookie);
        FormBody body = new FormBody.Builder()
                .add("csrf", csrf)
                .build();
        String response = post(BilibiliConstants.BILIBILI_VIP_EXPERIENCE_ADD_URL, cookie, body, BIGPOINT_REFERER_TASK);
        int code = parseCode(response);
        if (code == 0) {
            return true;
        }
        String msg = parseMessage(response);
        if (BilibiliConstants.isAlreadyCompleted(msg)) {
            return true;
        }
        AppLogger.log("兑换大会员经验失败: " + msg);
        return false;
    }

    // ==================== 内部数据类 ====================

    public static class LiveWalletStatus {
        public int silver;
        public int coin;
        public int silver2coinLeft;
    }

    public static class VipPrivilegeInfo {
        public int vipType;
        public int bCoinCouponState; // 0=未领取, 1=已领取
    }

    public static class VipBigPointTask {
        public String taskCode;
        public int state; // 0=未领取, 1=未完成, 3=已完成
        public String title;
        public int completeTimes;
        public int maxTimes;
    }

    public static class VipBigPointCombine {
        public int currentPoints;
        public List<VipBigPointTask> tasks = new ArrayList<>();

        public VipBigPointTask findTask(String taskCode) {
            for (VipBigPointTask task : tasks) {
                if (taskCode.equals(task.taskCode)) {
                    return task;
                }
            }
            return null;
        }
    }

    public static class VouchersInfo {
        public int state = -1; // 0=未兑换, 1=已兑换, 2=未完成
    }
}
