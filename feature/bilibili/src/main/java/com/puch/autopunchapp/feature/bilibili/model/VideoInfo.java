package com.puch.autopunchapp.feature.bilibili.model;

/**
 * B站视频信息
 */
public class VideoInfo {
    public final long aid;
    public final String bvid;
    public final String title;
    public final long ownerId;
    public final String ownerName;

    public VideoInfo(long aid, String bvid, String title, long ownerId, String ownerName) {
        this.aid = aid;
        this.bvid = bvid;
        this.title = title;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
    }
}
