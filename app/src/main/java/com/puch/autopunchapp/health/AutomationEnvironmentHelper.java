package com.puch.autopunchapp.health;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.core.content.ContextCompat;

import com.puch.autopunchapp.system.receiver.BootReceiver;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 自动化环境检查：电池优化、重启恢复与厂商自启动设置入口。
 */
public final class AutomationEnvironmentHelper {

    private AutomationEnvironmentHelper() {
    }

    public static boolean isIgnoringBatteryOptimizations(Context context) {
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return powerManager != null
                && powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    public static Intent buildBatteryOptimizationRequestIntent(Context context) {
        return new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + context.getPackageName()));
    }

    public static Intent buildAppDetailsIntent(Context context) {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.getPackageName()));
    }

    /**
     * 开机广播权限已授予且 BootReceiver 未被用户或系统禁用。
     */
    public static boolean isBootRecoveryConfigured(Context context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_BOOT_COMPLETED)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        ComponentName component = new ComponentName(context, BootReceiver.class);
        int state = context.getPackageManager().getComponentEnabledSetting(component);
        return state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                || state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    /**
     * 重新启用本应用自己的开机接收器；无需用户进入系统设置。
     */
    public static boolean ensureBootRecoveryEnabled(Context context) {
        if (!isBootRecoveryConfigured(context)) {
            try {
                context.getPackageManager().setComponentEnabledSetting(
                        new ComponentName(context, BootReceiver.class),
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP);
            } catch (RuntimeException e) {
                return false;
            }
        }
        return isBootRecoveryConfigured(context);
    }

    /**
     * 常见厂商会在系统层面额外限制后台自启动，原生 Android 无统一读取接口，
     * 因此只对识别到的厂商提示用户确认。
     */
    public static boolean requiresAutoStartCheck() {
        String manufacturer = manufacturerKey();
        return manufacturer.contains("xiaomi") || manufacturer.contains("redmi")
                || manufacturer.contains("huawei") || manufacturer.contains("honor")
                || manufacturer.contains("oppo") || manufacturer.contains("realme")
                || manufacturer.contains("oneplus") || manufacturer.contains("vivo")
                || manufacturer.contains("iqoo") || manufacturer.contains("meizu")
                || manufacturer.contains("samsung") || manufacturer.contains("lenovo")
                || manufacturer.contains("zte") || manufacturer.contains("nubia");
    }

    public static String getManufacturerLabel() {
        String manufacturer = Build.MANUFACTURER;
        if (manufacturer == null || manufacturer.trim().isEmpty()) {
            return "当前";
        }
        manufacturer = manufacturer.trim();
        return Character.toUpperCase(manufacturer.charAt(0)) + manufacturer.substring(1);
    }

    /**
     * 按厂商尝试打开自启动管理页；找不到时退回系统应用详情页。
     */
    public static Intent buildAutoStartSettingsIntent(Context context) {
        String manufacturer = manufacturerKey();
        List<ComponentName> candidates = new ArrayList<>();
        if (manufacturer.contains("xiaomi") || manufacturer.contains("redmi")) {
            candidates.add(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        } else if (manufacturer.contains("huawei")) {
            candidates.add(new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));
            candidates.add(new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.optimize.process.ProtectActivity"));
        } else if (manufacturer.contains("honor")) {
            candidates.add(new ComponentName("com.hihonor.systemmanager",
                    "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));
            candidates.add(new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));
        } else if (manufacturer.contains("oppo") || manufacturer.contains("realme")
                || manufacturer.contains("oneplus")) {
            candidates.add(new ComponentName("com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"));
            candidates.add(new ComponentName("com.oplus.safecenter",
                    "com.oplus.safecenter.permission.startup.StartupAppListActivity"));
            candidates.add(new ComponentName("com.oppo.safe",
                    "com.oppo.safe.permission.startup.StartupAppListActivity"));
            candidates.add(new ComponentName("com.oneplus.security",
                    "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"));
        } else if (manufacturer.contains("vivo") || manufacturer.contains("iqoo")) {
            candidates.add(new ComponentName("com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"));
            candidates.add(new ComponentName("com.iqoo.secure",
                    "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"));
            candidates.add(new ComponentName("com.iqoo.secure",
                    "com.iqoo.secure.safeguard.PurviewTabActivity"));
        } else if (manufacturer.contains("samsung")) {
            candidates.add(new ComponentName("com.samsung.android.lool",
                    "com.samsung.android.sm.battery.ui.BatteryActivity"));
            candidates.add(new ComponentName("com.samsung.android.sm_cn",
                    "com.samsung.android.sm.ui.battery.BatteryActivity"));
        } else if (manufacturer.contains("meizu")) {
            candidates.add(new ComponentName("com.meizu.safe",
                    "com.meizu.safe.permission.SmartBGActivity"));
            candidates.add(new ComponentName("com.meizu.safe",
                    "com.meizu.safe.permission.SecurePermissionActivity"));
        }

        PackageManager packageManager = context.getPackageManager();
        for (ComponentName component : candidates) {
            Intent intent = new Intent().setComponent(component);
            if (intent.resolveActivity(packageManager) != null) {
                return intent;
            }
        }
        return buildAppDetailsIntent(context);
    }

    private static String manufacturerKey() {
        return Build.MANUFACTURER == null
                ? "" : Build.MANUFACTURER.trim().toLowerCase(Locale.ROOT);
    }
}
