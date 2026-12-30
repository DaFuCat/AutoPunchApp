package com.puch.autopunchapp.feature.checkin.util;

import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.core.security.SecretPreferences;
import com.puch.autopunchapp.feature.checkin.model.CheckInAddress;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class CheckInSettings {
    private static final String PREFS_NAME = "AutoPunchPrefs";
    private static final String KEY_CHECKIN_ADDRESSES = "checkin_addresses";
    private static final String KEY_LAST_EVENING_CHECK_DATE = "checkin_last_evening_check_date";

    private final SharedPreferences prefs;
    private final SecretPreferences secretPrefs;
    private final AppSettings appSettings;

    public CheckInSettings(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.secretPrefs = new SecretPreferences(context, prefs);
        this.secretPrefs.migrateAll(KEY_CHECKIN_ADDRESSES);
        this.appSettings = new AppSettings(context);
    }

    public List<CheckInAddress> getCheckInAddresses() {
        List<CheckInAddress> list = new ArrayList<>();
        String json = secretPrefs.getString(KEY_CHECKIN_ADDRESSES, "");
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
        secretPrefs.putString(KEY_CHECKIN_ADDRESSES, array.toString());
    }

    public CheckInAddress getSelectedAddress() {
        String selectedId = appSettings.getSelectedAddressId();
        if (selectedId.isEmpty()) return null;
        for (CheckInAddress a : getCheckInAddresses()) {
            if (selectedId.equals(a.id)) {
                return a;
            }
        }
        return null;
    }

    /**
     * 最近一次确认完成下班打卡的本地日期（ISO 格式 yyyy-MM-dd）。
     */
    public String getLastEveningCheckDate() {
        return prefs.getString(KEY_LAST_EVENING_CHECK_DATE, "");
    }

    public void setLastEveningCheckDate(String date) {
        prefs.edit().putString(KEY_LAST_EVENING_CHECK_DATE, date).apply();
    }
}
