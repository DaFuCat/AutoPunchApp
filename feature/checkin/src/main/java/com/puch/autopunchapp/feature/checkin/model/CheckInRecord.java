package com.puch.autopunchapp.feature.checkin.model;

/**
 * 打卡记录数据实体
 */
public class CheckInRecord {
    public String punchTime;
    public String location;
    public boolean inRange;
    public boolean commonDevice;

    public CheckInRecord(String punchTime, String location, boolean inRange, boolean commonDevice) {
        this.punchTime = punchTime;
        this.location = location;
        this.inRange = inRange;
        this.commonDevice = commonDevice;
    }
}
