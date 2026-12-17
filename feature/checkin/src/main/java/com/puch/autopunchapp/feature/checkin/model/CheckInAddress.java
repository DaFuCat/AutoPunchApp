package com.puch.autopunchapp.feature.checkin.model;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * 打卡地址数据实体
 */
public class CheckInAddress {
    public String id;
    public String name;
    public String address;
    public double longitude;
    public double latitude;

    public CheckInAddress() {
    }

    public CheckInAddress(String id, String name, String address, double longitude, double latitude) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.longitude = longitude;
        this.latitude = latitude;
    }

    public JSONObject toJson() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", id);
            obj.put("name", name);
            obj.put("address", address);
            obj.put("longitude", longitude);
            obj.put("latitude", latitude);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return obj;
    }

    public static CheckInAddress fromJson(JSONObject obj) {
        CheckInAddress a = new CheckInAddress();
        a.id = obj.optString("id", "");
        a.name = obj.optString("name", "");
        a.address = obj.optString("address", "");
        a.longitude = obj.optDouble("longitude", 0);
        a.latitude = obj.optDouble("latitude", 0);
        return a;
    }
}
