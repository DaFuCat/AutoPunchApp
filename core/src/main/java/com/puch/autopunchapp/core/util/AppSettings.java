package com.puch.autopunchapp.core.util;

import com.puch.autopunchapp.core.theme.AppTheme;
import com.puch.autopunchapp.core.network.UpdateVersion;
import com.puch.autopunchapp.core.security.SecretPreferences;

import android.content.Context;
import android.content.SharedPreferences;

public class AppSettings {
    private static final String PREFS_NAME = "AutoPunchPrefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_BAIDU_API_KEY = "baidu_api_key";
    private static final String KEY_BAIDU_SECRET_KEY = "baidu_secret_key";
    private static final String KEY_AUTHORIZATION = "authorization";
    private static final String KEY_ENABLE_MORNING = "enable_morning";
    private static final String KEY_ENABLE_EVENING = "enable_evening";
    private static final String KEY_ENABLE_TEST = "enable_test";
    private static final String KEY_ENABLE_SIMULATE = "enable_simulate";
    private static final String KEY_TIEBA_COOKIE = "tieba_cookie";
    private static final String KEY_TIEBA_USER_ID = "tieba_user_id";
    private static final String KEY_ENABLE_TIEBA_AUTO = "enable_tieba_auto";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_SELECTED_ADDRESS_ID = "selected_address_id";
    private static final String KEY_CHECKIN_BASE_LNG = "checkin_base_lng";
    private static final String KEY_CHECKIN_BASE_LAT = "checkin_base_lat";
    private static final String KEY_CHECKIN_ADDRESS = "checkin_address";
    private static final String KEY_ENABLE_SERVICE = "enable_service";
    private static final String KEY_ENABLE_TIEBA_SERVICE = "enable_tieba_service";
    private static final String KEY_ENABLE_CHECK_IN_MODULE = "enable_check_in_module";
    private static final String KEY_ENABLE_TIEBA_MODULE = "enable_tieba_module";
    private static final String KEY_ENABLE_BILIBILI_MODULE = "enable_bilibili_module";
    private static final String KEY_ENABLE_HEYBOX_MODULE = "enable_heybox_module";
    private static final String KEY_HEYBOX_COOKIE = "heybox_cookie";
    private static final String KEY_HEYBOX_ID = "heybox_id";
    private static final String KEY_HEYBOX_DEVICE_ID = "heybox_device_id";
    private static final String KEY_HEYBOX_DEVICE_MODEL = "heybox_device_model";
    private static final String KEY_HEYBOX_OS_VERSION = "heybox_os_version";
    private static final String KEY_ENABLE_HEYBOX_AUTO = "enable_heybox_auto";
    private static final String KEY_BILIBILI_COOKIE = "bilibili_cookie";
    private static final String KEY_BILIBILI_USER_ID = "bilibili_user_id";
    private static final String KEY_ENABLE_BILIBILI_AUTO = "enable_bilibili_auto";
    private static final String KEY_ENABLE_BILIBILI_CHARGE = "enable_bilibili_charge";
    private static final String KEY_BILIBILI_CHARGE_UP_ID = "bilibili_charge_up_id";
    private static final String KEY_ENABLE_BILIBILI_DAILY_TASK = "enable_bilibili_daily_task";
    private static final String KEY_ENABLE_BILIBILI_LIVE_TASK = "enable_bilibili_live_task";
    private static final String KEY_ENABLE_BILIBILI_MANGA_TASK = "enable_bilibili_manga_task";
    private static final String KEY_ENABLE_BILIBILI_VIP_TASK = "enable_bilibili_vip_task";
    private static final String KEY_ENABLE_BILIBILI_BIGPOINT_TASK = "enable_bilibili_bigpoint_task";
    private static final String KEY_SHOW_LOG_PANEL = "show_log_panel";
    private static final String KEY_THEME_ID = "theme_id";
    private static final String KEY_RECEIVE_PREVIEW_UPDATES = "receive_preview_updates";

    /**
     * 旧版本以明文存放在 AutoPunchPrefs 的敏感字段。构造时会主动迁移，
     * 避免用户尚未再次打开对应页面时，明文仍长期留在设备上。
     */
    private static final String[] SECRET_KEYS = {
            KEY_USERNAME, KEY_PASSWORD, KEY_BAIDU_API_KEY, KEY_BAIDU_SECRET_KEY,
            KEY_AUTHORIZATION, KEY_TIEBA_COOKIE, KEY_TIEBA_USER_ID, KEY_DEVICE_ID,
            KEY_USER_ID, KEY_HEYBOX_COOKIE, KEY_HEYBOX_ID, KEY_HEYBOX_DEVICE_ID,
            KEY_BILIBILI_COOKIE, KEY_BILIBILI_USER_ID, KEY_CHECKIN_BASE_LNG,
            KEY_CHECKIN_BASE_LAT, KEY_CHECKIN_ADDRESS
    };

    private final SharedPreferences prefs;
    private final SecretPreferences secretPrefs;
    private final boolean defaultReceivePreviewUpdates;
    private final Context appContext;
    private static volatile Boolean cachedPrereleaseBuild;

    public AppSettings(Context context) {
        Context appContext = context.getApplicationContext();
        this.appContext = appContext;
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.secretPrefs = new SecretPreferences(appContext, prefs);
        this.secretPrefs.migrateAll(SECRET_KEYS);
        this.defaultReceivePreviewUpdates = isPrereleaseBuild(appContext);
    }

    public Context getContext() {
        return appContext;
    }

    private static boolean isPrereleaseBuild(Context context) {
        Boolean cached = cachedPrereleaseBuild;
        if (cached != null) {
            return cached;
        }
        boolean result = false;
        try {
            String versionName = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
            UpdateVersion version = UpdateVersion.parseVersion(versionName);
            result = version != null && version.isPrerelease();
        } catch (Exception e) {
            result = false;
        }
        cachedPrereleaseBuild = result;
        return result;
    }

    public String getUsername() {
        return secretPrefs.getString(KEY_USERNAME, "");
    }

    public void setUsername(String username) {
        secretPrefs.putString(KEY_USERNAME, username);
    }

    public String getPassword() {
        return secretPrefs.getString(KEY_PASSWORD, "");
    }

    public void setPassword(String password) {
        secretPrefs.putString(KEY_PASSWORD, password);
    }

    public String getBaiduApiKey() {
        return secretPrefs.getString(KEY_BAIDU_API_KEY, "");
    }

    public void setBaiduApiKey(String key) {
        secretPrefs.putString(KEY_BAIDU_API_KEY, key);
    }

    public String getBaiduSecretKey() {
        return secretPrefs.getString(KEY_BAIDU_SECRET_KEY, "");
    }

    public void setBaiduSecretKey(String key) {
        secretPrefs.putString(KEY_BAIDU_SECRET_KEY, key);
    }

    public String getAuthorization() {
        return secretPrefs.getString(KEY_AUTHORIZATION, "");
    }

    public void setAuthorization(String authorization) {
        secretPrefs.putString(KEY_AUTHORIZATION, authorization);
    }

    public boolean isEnableMorning() {
        return prefs.getBoolean(KEY_ENABLE_MORNING, true);
    }

    public void setEnableMorning(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_MORNING, enable).apply();
    }

    public boolean isEnableEvening() {
        return prefs.getBoolean(KEY_ENABLE_EVENING, true);
    }

    public void setEnableEvening(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_EVENING, enable).apply();
    }

    public boolean isEnableTest() {
        return prefs.getBoolean(KEY_ENABLE_TEST, false);
    }

    public void setEnableTest(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_TEST, enable).apply();
    }

    public boolean isEnableSimulate() {
        return prefs.getBoolean(KEY_ENABLE_SIMULATE, false);
    }

    public void setEnableSimulate(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_SIMULATE, enable).apply();
    }

    public String getTiebaCookie() {
        return secretPrefs.getString(KEY_TIEBA_COOKIE, "");
    }

    public void setTiebaCookie(String cookie) {
        secretPrefs.putString(KEY_TIEBA_COOKIE, cookie);
    }

    public String getTiebaUserId() {
        return secretPrefs.getString(KEY_TIEBA_USER_ID, "");
    }

    public void setTiebaUserId(String userId) {
        secretPrefs.putString(KEY_TIEBA_USER_ID, userId);
    }

    public boolean isEnableTiebaAuto() {
        return prefs.getBoolean(KEY_ENABLE_TIEBA_AUTO, false);
    }

    public void setEnableTiebaAuto(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_TIEBA_AUTO, enable).apply();
    }

    public String getDeviceId() {
        return secretPrefs.getString(KEY_DEVICE_ID, "");
    }

    public void setDeviceId(String deviceId) {
        secretPrefs.putString(KEY_DEVICE_ID, deviceId);
    }

    public String getUserId() {
        return secretPrefs.getString(KEY_USER_ID, "");
    }

    public void setUserId(String userId) {
        secretPrefs.putString(KEY_USER_ID, userId);
    }

    public String getSelectedAddressId() {
        return prefs.getString(KEY_SELECTED_ADDRESS_ID, "");
    }

    public void setSelectedAddressId(String id) {
        prefs.edit().putString(KEY_SELECTED_ADDRESS_ID, id).apply();
    }

    public String getCheckinBaseLng() {
        return secretPrefs.getString(KEY_CHECKIN_BASE_LNG, "");
    }

    public void setCheckinBaseLng(String lng) {
        secretPrefs.putString(KEY_CHECKIN_BASE_LNG, lng);
    }

    public String getCheckinBaseLat() {
        return secretPrefs.getString(KEY_CHECKIN_BASE_LAT, "");
    }

    public void setCheckinBaseLat(String lat) {
        secretPrefs.putString(KEY_CHECKIN_BASE_LAT, lat);
    }

    public String getCheckinAddress() {
        return secretPrefs.getString(KEY_CHECKIN_ADDRESS, "");
    }

    public void setCheckinAddress(String address) {
        secretPrefs.putString(KEY_CHECKIN_ADDRESS, address);
    }

    public boolean isEnableService() {
        return prefs.getBoolean(KEY_ENABLE_SERVICE, false);
    }

    public void setEnableService(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_SERVICE, enable).apply();
    }

    public boolean isEnableTiebaService() {
        return prefs.getBoolean(KEY_ENABLE_TIEBA_SERVICE, false);
    }

    public void setEnableTiebaService(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_TIEBA_SERVICE, enable).apply();
    }

    /**
     * 贴吧自动任务是否开启。兼容旧版本分别保存的自动签到与服务开关，任意一个为 true 即视为开启。
     */
    public boolean isTiebaAutoTaskEnabled() {
        return isEnableTiebaAuto() || isEnableTiebaService();
    }

    /**
     * 统一设置贴吧自动任务开关，同时保持两个历史开关值一致。
     */
    public void setTiebaAutoTaskEnabled(boolean enable) {
        setEnableTiebaAuto(enable);
        setEnableTiebaService(enable);
    }

    public boolean isEnableCheckInModule() {
        return prefs.getBoolean(KEY_ENABLE_CHECK_IN_MODULE, true);
    }

    public void setEnableCheckInModule(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_CHECK_IN_MODULE, enable).apply();
    }

    public boolean isEnableTiebaModule() {
        return prefs.getBoolean(KEY_ENABLE_TIEBA_MODULE, true);
    }

    public void setEnableTiebaModule(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_TIEBA_MODULE, enable).apply();
    }

    public boolean isEnableBilibiliModule() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_MODULE, true);
    }

    public void setEnableBilibiliModule(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_MODULE, enable).apply();
    }

    public boolean isEnableHeyboxModule() {
        return prefs.getBoolean(KEY_ENABLE_HEYBOX_MODULE, true);
    }

    public void setEnableHeyboxModule(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_HEYBOX_MODULE, enable).apply();
    }

    public String getHeyboxCookie() {
        return secretPrefs.getString(KEY_HEYBOX_COOKIE, "");
    }

    public void setHeyboxCookie(String cookie) {
        secretPrefs.putString(KEY_HEYBOX_COOKIE, cookie);
    }

    public String getHeyboxId() {
        return secretPrefs.getString(KEY_HEYBOX_ID, "");
    }

    public void setHeyboxId(String heyboxId) {
        secretPrefs.putString(KEY_HEYBOX_ID, heyboxId);
    }

    public String getHeyboxDeviceId() {
        return secretPrefs.getString(KEY_HEYBOX_DEVICE_ID, "");
    }

    public void setHeyboxDeviceId(String deviceId) {
        secretPrefs.putString(KEY_HEYBOX_DEVICE_ID, deviceId);
    }

    public String getHeyboxDeviceModel() {
        return prefs.getString(KEY_HEYBOX_DEVICE_MODEL, "Pixel 7");
    }

    public void setHeyboxDeviceModel(String model) {
        prefs.edit().putString(KEY_HEYBOX_DEVICE_MODEL, model).apply();
    }

    public String getHeyboxOsVersion() {
        return prefs.getString(KEY_HEYBOX_OS_VERSION, "14");
    }

    public void setHeyboxOsVersion(String version) {
        prefs.edit().putString(KEY_HEYBOX_OS_VERSION, version).apply();
    }

    public boolean isEnableHeyboxAuto() {
        return prefs.getBoolean(KEY_ENABLE_HEYBOX_AUTO, false);
    }

    public void setEnableHeyboxAuto(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_HEYBOX_AUTO, enable).apply();
    }

    public String getBilibiliCookie() {
        return secretPrefs.getString(KEY_BILIBILI_COOKIE, "");
    }

    public void setBilibiliCookie(String cookie) {
        secretPrefs.putString(KEY_BILIBILI_COOKIE, cookie);
    }

    public String getBilibiliUserId() {
        return secretPrefs.getString(KEY_BILIBILI_USER_ID, "");
    }

    public void setBilibiliUserId(String userId) {
        secretPrefs.putString(KEY_BILIBILI_USER_ID, userId);
    }

    public boolean isEnableBilibiliAuto() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_AUTO, false);
    }

    public void setEnableBilibiliAuto(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_AUTO, enable).apply();
    }

    public boolean isEnableBilibiliCharge() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_CHARGE, true);
    }

    public void setEnableBilibiliCharge(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_CHARGE, enable).apply();
    }

    public String getBilibiliChargeUpId() {
        return prefs.getString(KEY_BILIBILI_CHARGE_UP_ID, "");
    }

    public void setBilibiliChargeUpId(String upId) {
        prefs.edit().putString(KEY_BILIBILI_CHARGE_UP_ID, upId).apply();
    }

    public boolean isEnableBilibiliDailyTask() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_DAILY_TASK, true);
    }

    public void setEnableBilibiliDailyTask(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_DAILY_TASK, enable).apply();
    }

    public boolean isEnableBilibiliLiveTask() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_LIVE_TASK, true);
    }

    public void setEnableBilibiliLiveTask(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_LIVE_TASK, enable).apply();
    }

    public boolean isEnableBilibiliMangaTask() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_MANGA_TASK, true);
    }

    public void setEnableBilibiliMangaTask(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_MANGA_TASK, enable).apply();
    }

    public boolean isEnableBilibiliVipTask() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_VIP_TASK, true);
    }

    public void setEnableBilibiliVipTask(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_VIP_TASK, enable).apply();
    }

    public boolean isEnableBilibiliBigPointTask() {
        return prefs.getBoolean(KEY_ENABLE_BILIBILI_BIGPOINT_TASK, true);
    }

    public void setEnableBilibiliBigPointTask(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_BILIBILI_BIGPOINT_TASK, enable).apply();
    }

    public boolean isShowLogPanel() {
        return prefs.getBoolean(KEY_SHOW_LOG_PANEL, false);
    }

    public void setShowLogPanel(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_LOG_PANEL, show).apply();
    }

    public String getThemeId() {
        return prefs.getString(KEY_THEME_ID, AppTheme.MIST.getId());
    }

    public void setThemeId(String themeId) {
        prefs.edit().putString(KEY_THEME_ID, themeId).apply();
    }

    /**
     * 是否接收预览版更新。预览版安装包默认开启，正式版默认关闭；
     * 用户手动设置后以用户选择为准。
     */
    public boolean isReceivePreviewUpdates() {
        return prefs.getBoolean(KEY_RECEIVE_PREVIEW_UPDATES, defaultReceivePreviewUpdates);
    }

    public void setReceivePreviewUpdates(boolean receive) {
        prefs.edit().putBoolean(KEY_RECEIVE_PREVIEW_UPDATES, receive).apply();
    }
}
