package com.puch.autopunchapp.core.util;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.feature.checkin.model.CheckInAddress;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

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
    private static final String KEY_CHECKIN_ADDRESSES = "checkin_addresses";
    private static final String KEY_SELECTED_ADDRESS_ID = "selected_address_id";
    private static final String KEY_ENABLE_SERVICE = "enable_service";
    private static final String KEY_ENABLE_TIEBA_SERVICE = "enable_tieba_service";
    private static final String KEY_ENABLE_CHECK_IN_MODULE = "enable_check_in_module";
    private static final String KEY_ENABLE_TIEBA_MODULE = "enable_tieba_module";

    private final SharedPreferences prefs;

    public AppSettings(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public void setUsername(String username) {
        prefs.edit().putString(KEY_USERNAME, username).apply();
    }

    public String getPassword() {
        return prefs.getString(KEY_PASSWORD, "");
    }

    public void setPassword(String password) {
        prefs.edit().putString(KEY_PASSWORD, password).apply();
    }

    public String getBaiduApiKey() {
        return prefs.getString(KEY_BAIDU_API_KEY, "");
    }

    public void setBaiduApiKey(String key) {
        prefs.edit().putString(KEY_BAIDU_API_KEY, key).apply();
    }

    public String getBaiduSecretKey() {
        return prefs.getString(KEY_BAIDU_SECRET_KEY, "");
    }

    public void setBaiduSecretKey(String key) {
        prefs.edit().putString(KEY_BAIDU_SECRET_KEY, key).apply();
    }

    public String getAuthorization() {
        return prefs.getString(KEY_AUTHORIZATION, "");
    }

    public void setAuthorization(String authorization) {
        prefs.edit().putString(KEY_AUTHORIZATION, authorization).apply();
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
        return prefs.getString(KEY_TIEBA_COOKIE, "");
    }

    public void setTiebaCookie(String cookie) {
        prefs.edit().putString(KEY_TIEBA_COOKIE, cookie).apply();
    }

    public String getTiebaUserId() {
        return prefs.getString(KEY_TIEBA_USER_ID, "");
    }

    public void setTiebaUserId(String userId) {
        prefs.edit().putString(KEY_TIEBA_USER_ID, userId).apply();
    }

    public boolean isEnableTiebaAuto() {
        return prefs.getBoolean(KEY_ENABLE_TIEBA_AUTO, false);
    }

    public void setEnableTiebaAuto(boolean enable) {
        prefs.edit().putBoolean(KEY_ENABLE_TIEBA_AUTO, enable).apply();
    }

    public String getDeviceId() {
        String deviceId = prefs.getString(KEY_DEVICE_ID, "");
        return deviceId.isEmpty() ? com.puch.autopunchapp.core.config.AppConfig.CHECKIN_DEVICE_ID : deviceId;
    }

    public void setDeviceId(String deviceId) {
        prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply();
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public void setUserId(String userId) {
        prefs.edit().putString(KEY_USER_ID, userId).apply();
    }

    public List<CheckInAddress> getCheckInAddresses() {
        List<CheckInAddress> list = new ArrayList<>();
        String json = prefs.getString(KEY_CHECKIN_ADDRESSES, "");
        if (json.isEmpty()) return list;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                list.add(CheckInAddress.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void setCheckInAddresses(List<CheckInAddress> addresses) {
        JSONArray array = new JSONArray();
        for (CheckInAddress a : addresses) {
            array.put(a.toJson());
        }
        prefs.edit().putString(KEY_CHECKIN_ADDRESSES, array.toString()).apply();
    }

    public String getSelectedAddressId() {
        return prefs.getString(KEY_SELECTED_ADDRESS_ID, "");
    }

    public void setSelectedAddressId(String id) {
        prefs.edit().putString(KEY_SELECTED_ADDRESS_ID, id).apply();
    }

    public CheckInAddress getSelectedAddress() {
        String selectedId = getSelectedAddressId();
        if (selectedId.isEmpty()) return null;
        for (CheckInAddress a : getCheckInAddresses()) {
            if (selectedId.equals(a.id)) {
                return a;
            }
        }
        return null;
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
}
