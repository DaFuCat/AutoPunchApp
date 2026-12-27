package com.puch.autopunchapp.core.permission;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.puch.autopunchapp.core.R;
import com.puch.autopunchapp.core.util.AppLogger;

import java.util.ArrayList;
import java.util.List;

/**
 * 自动任务所需的系统权限：精确闹钟与通知。
 */
public final class TaskPermissionHelper {

    private static final String TAG = "TaskPermissionHelper";

    private TaskPermissionHelper() {
    }

    /**
     * Android 12 及以上需要“闹钟和提醒”权限才能设置精确闹钟；更早版本无需该权限。
     */
    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    /**
     * Android 13 及以上是否还需要申请通知运行时权限。
     */
    public static boolean needsNotificationRuntimePermission(Context context) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 是否已获得通知运行时权限，并且应用通知总开关处于开启状态。
     */
    public static boolean hasNotificationPermission(Context context) {
        if (needsNotificationRuntimePermission(context)) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static boolean areAllPermissionsGranted(Context context) {
        return canScheduleExactAlarms(context) && hasNotificationPermission(context);
    }

    public static List<String> getMissingPermissionLabels(Context context) {
        List<String> labels = new ArrayList<>();
        if (!canScheduleExactAlarms(context)) {
            labels.add(context.getString(R.string.automation_permission_label_exact_alarm));
        }
        if (!hasNotificationPermission(context)) {
            labels.add(context.getString(R.string.automation_permission_label_notification));
        }
        return labels;
    }

    public static String getMissingPermissionText(Context context) {
        return TextUtils.join("、", getMissingPermissionLabels(context));
    }

    public static Intent buildExactAlarmSettingsIntent(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + context.getPackageName()));
        }
        return buildAppDetailsIntent(context);
    }

    public static Intent buildNotificationSettingsIntent(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
        }
        return buildAppDetailsIntent(context);
    }

    private static Intent buildAppDetailsIntent(Context context) {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.getPackageName()));
    }

    public static boolean openExactAlarmSettings(Activity activity) {
        try {
            activity.startActivity(buildExactAlarmSettingsIntent(activity));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            AppLogger.log(TAG + ": 无法打开精确闹钟设置: " + e.getMessage());
            return openAppDetailsSettings(activity);
        }
    }

    public static boolean openNotificationSettings(Activity activity) {
        try {
            activity.startActivity(buildNotificationSettingsIntent(activity));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            AppLogger.log(TAG + ": 无法打开通知设置: " + e.getMessage());
            return openAppDetailsSettings(activity);
        }
    }

    private static boolean openAppDetailsSettings(Activity activity) {
        try {
            activity.startActivity(buildAppDetailsIntent(activity));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            AppLogger.log(TAG + ": 无法打开应用详情设置: " + e.getMessage());
            return false;
        }
    }

    /**
     * 开启自动任务时若权限不完整，弹出引导提示。用户确认后进入权限页。
     */
    public static void promptIfMissing(Activity activity) {
        if (areAllPermissionsGranted(activity)) {
            return;
        }
        String missing = getMissingPermissionText(activity);
        String message = activity.getString(R.string.automation_permission_dialog_message, missing);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.automation_permission_dialog_title)
                .setMessage(message)
                .setPositiveButton(R.string.automation_permission_dialog_positive, (dialog, which) ->
                        activity.startActivity(new Intent(activity, AutomationPermissionActivity.class)))
                .setNegativeButton(R.string.automation_permission_dialog_negative, null)
                .show();
    }
}
