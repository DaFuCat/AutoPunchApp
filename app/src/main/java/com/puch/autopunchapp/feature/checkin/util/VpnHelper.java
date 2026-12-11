package com.puch.autopunchapp.feature.checkin.util;

import android.content.Context;
import android.content.Intent;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import com.puch.autopunchapp.core.util.AppLogger;

import java.net.UnknownHostException;

/**
 * VPN 辅助工具类
 * 负责检测网络异常并启动 EasyConnect
 */
public class VpnHelper {

    private static final String[] EASYCONNECT_PACKAGES = {
            "com.sangfor.vpn.client.phone",
            "com.sangfor.ec.android",
            "com.sangfor.sslvpn.android",
            "com.sangfor.vpn.android",
            "cn.egame.universalplatform.sangforvpn",
            "com.sangfor.atrust",
            "com.sangfor.moa"
    };

    /**
     * 判断异常是否为网络连接类错误（可能是 VPN 未连接导致）
     */
    public static boolean isNetworkConnectionError(Exception e) {
        return e instanceof UnknownHostException
                || e instanceof SocketTimeoutException
                || e instanceof ConnectException;
    }

    /**
     * 尝试启动 EasyConnect 应用
     *
     * @param context 上下文
     * @return 是否成功启动
     */
    public static boolean launchEasyConnect(Context context) {
        Context appContext = context.getApplicationContext();
        for (String pkg : EASYCONNECT_PACKAGES) {
            Intent intent = appContext.getPackageManager().getLaunchIntentForPackage(pkg);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                appContext.startActivity(intent);
                AppLogger.log("已自动启动 EasyConnect (" + pkg + ")，请确保 VPN 连接成功");
                return true;
            }
        }
        AppLogger.log("未找到 EasyConnect 应用，请检查是否已安装");
        return false;
    }
}
