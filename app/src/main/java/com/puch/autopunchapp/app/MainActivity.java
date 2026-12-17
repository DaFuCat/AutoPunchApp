package com.puch.autopunchapp.app;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.feature.checkin.ui.fragment.CheckInFragment;
import com.puch.autopunchapp.feature.settings.ui.fragment.SettingsFragment;
import com.puch.autopunchapp.feature.tieba.ui.fragment.TiebaSignFragment;
import com.puch.autopunchapp.system.receiver.CheckInAlarmReceiver;
import com.puch.autopunchapp.system.receiver.UpdateDownloadReceiver;
import com.puch.autopunchapp.system.service.TestReminderService;
import com.puch.autopunchapp.core.network.UpdateChecker;
import com.puch.autopunchapp.core.network.UpdateDownloader;
import com.puch.autopunchapp.core.network.UpdateInfo;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.util.Calendar;
import java.util.Random;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private CheckInFragment checkInFragment;
    private TiebaSignFragment tiebaSignFragment;
    private SettingsFragment settingsFragment;
    private Fragment activeFragment;
    private AlertDialog downloadProgressDialog;
    private ProgressBar downloadProgressBar;
    private TextView downloadProgressText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initFragments();
        initBottomNavigation();
        checkForUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncTestService();
        refreshModuleUi();
    }

    private void initFragments() {
        AppSettings settings = new AppSettings(this);
        boolean enableCheckIn = settings.isEnableCheckInModule();
        boolean enableTieba = settings.isEnableTiebaModule();

        settingsFragment = new SettingsFragment();
        androidx.fragment.app.FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.add(R.id.fragment_container, settingsFragment).hide(settingsFragment);

        if (enableTieba) {
            tiebaSignFragment = new TiebaSignFragment();
            transaction.add(R.id.fragment_container, tiebaSignFragment).hide(tiebaSignFragment);
        }

        if (enableCheckIn) {
            checkInFragment = new CheckInFragment();
            transaction.add(R.id.fragment_container, checkInFragment);
            activeFragment = checkInFragment;
        } else if (enableTieba) {
            transaction.show(tiebaSignFragment);
            activeFragment = tiebaSignFragment;
        } else {
            transaction.show(settingsFragment);
            activeFragment = settingsFragment;
        }

        transaction.commitAllowingStateLoss();
    }

    private void initBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        AppSettings settings = new AppSettings(this);
        boolean enableCheckIn = settings.isEnableCheckInModule();
        boolean enableTieba = settings.isEnableTiebaModule();

        bottomNav.getMenu().findItem(R.id.nav_check_in).setVisible(enableCheckIn);
        bottomNav.getMenu().findItem(R.id.nav_tieba).setVisible(enableTieba);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_check_in && checkInFragment != null) {
                switchFragment(checkInFragment);
            } else if (id == R.id.nav_tieba && tiebaSignFragment != null) {
                switchFragment(tiebaSignFragment);
            } else if (id == R.id.nav_settings) {
                switchFragment(settingsFragment);
            }
            return true;
        });
    }

    private void switchFragment(Fragment target) {
        if (target == activeFragment) return;
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(target)
                .commitAllowingStateLoss();
        activeFragment = target;
    }

    public void refreshModuleUi() {
        AppSettings settings = new AppSettings(this);
        boolean enableCheckIn = settings.isEnableCheckInModule();
        boolean enableTieba = settings.isEnableTiebaModule();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.getMenu().findItem(R.id.nav_check_in).setVisible(enableCheckIn);
        bottomNav.getMenu().findItem(R.id.nav_tieba).setVisible(enableTieba);

        androidx.fragment.app.FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        if (enableCheckIn) {
            if (checkInFragment == null) {
                checkInFragment = new CheckInFragment();
                transaction.add(R.id.fragment_container, checkInFragment).hide(checkInFragment);
            }
        } else if (checkInFragment != null) {
            transaction.remove(checkInFragment);
            checkInFragment = null;
        }

        if (enableTieba) {
            if (tiebaSignFragment == null) {
                tiebaSignFragment = new TiebaSignFragment();
                transaction.add(R.id.fragment_container, tiebaSignFragment).hide(tiebaSignFragment);
            }
        } else if (tiebaSignFragment != null) {
            transaction.remove(tiebaSignFragment);
            tiebaSignFragment = null;
        }

        if ((activeFragment == checkInFragment && !enableCheckIn) ||
                (activeFragment == tiebaSignFragment && !enableTieba)) {
            transaction.hide(activeFragment);
            if (enableCheckIn) {
                transaction.show(checkInFragment);
                activeFragment = checkInFragment;
                bottomNav.setSelectedItemId(R.id.nav_check_in);
            } else if (enableTieba) {
                transaction.show(tiebaSignFragment);
                activeFragment = tiebaSignFragment;
                bottomNav.setSelectedItemId(R.id.nav_tieba);
            } else {
                transaction.show(settingsFragment);
                activeFragment = settingsFragment;
                bottomNav.setSelectedItemId(R.id.nav_settings);
            }
        }

        transaction.commitAllowingStateLoss();
    }

    public void refreshModuleVisibility() {
        boolean wasCheckInEnabled = checkInFragment != null;
        boolean wasTiebaEnabled = tiebaSignFragment != null;

        refreshModuleUi();

        AppSettings settings = new AppSettings(this);
        boolean enableCheckIn = settings.isEnableCheckInModule();
        boolean enableTieba = settings.isEnableTiebaModule();

        if (enableCheckIn && !wasCheckInEnabled) {
            scheduleCheckInAlarms(this);
            AppLogger.log(TAG + ": 上班打卡模块已开启，恢复后台闹钟");
        } else if (!enableCheckIn && wasCheckInEnabled) {
            cancelCheckInAlarms(this);
            AppLogger.log(TAG + ": 上班打卡模块已关闭，取消后台闹钟");
        }

        if (enableTieba && !wasTiebaEnabled) {
            scheduleTiebaAlarm(this);
            AppLogger.log(TAG + ": 贴吧签到模块已开启，恢复后台闹钟");
        } else if (!enableTieba && wasTiebaEnabled) {
            cancelTiebaAlarm(this);
            AppLogger.log(TAG + ": 贴吧签到模块已关闭，取消后台闹钟");
        }
    }

    private void checkForUpdate() {
        new Thread(() -> {
            try {
                String currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                UpdateChecker checker = new UpdateChecker();
                UpdateInfo info = checker.checkForUpdate(currentVersion);
                if (info != null) {
                    runOnUiThread(() -> showUpdateDialog(info));
                }
            } catch (Exception e) {
                AppLogger.log(TAG + ": 检查更新异常: " + e.getMessage());
            }
        }).start();
    }

    private void showUpdateDialog(UpdateInfo info) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_update, null);
        builder.setView(view);
        builder.setCancelable(false);

        TextView tvVersion = view.findViewById(R.id.tv_update_version);
        TextView tvChangelog = view.findViewById(R.id.tv_update_changelog);
        Button btnCancel = view.findViewById(R.id.btn_cancel);
        Button btnConfirm = view.findViewById(R.id.btn_confirm);

        tvVersion.setText("新版本: v" + info.getVersionName());
        tvChangelog.setText(info.getChangelog());

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            showDownloadProgress();
            UpdateDownloader.downloadApk(this, info, new UpdateDownloader.ProgressListener() {
                @Override
                public void onProgress(long bytesRead, long totalBytes) {
                    runOnUiThread(() -> {
                        if (downloadProgressDialog == null || !downloadProgressDialog.isShowing()) return;
                        if (totalBytes > 0) {
                            int progress = (int) (bytesRead * 100 / totalBytes);
                            downloadProgressBar.setProgress(progress);
                            downloadProgressText.setText(progress + "%");
                        } else {
                            downloadProgressText.setText("下载中...");
                        }
                    });
                }

                @Override
                public void onSuccess(File apkFile) {
                    runOnUiThread(() -> {
                        if (downloadProgressDialog != null && downloadProgressDialog.isShowing()) {
                            downloadProgressDialog.dismiss();
                        }
                        Toast.makeText(MainActivity.this, "下载完成，正在安装", Toast.LENGTH_SHORT).show();
                        UpdateDownloadReceiver.installApk(MainActivity.this, apkFile);
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        if (downloadProgressDialog != null && downloadProgressDialog.isShowing()) {
                            downloadProgressDialog.dismiss();
                        }
                        Toast.makeText(MainActivity.this, "下载失败: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        dialog.show();
    }

    private void showDownloadProgress() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_download_progress, null);
        builder.setView(view);
        builder.setCancelable(false);

        downloadProgressBar = view.findViewById(R.id.progress_bar);
        downloadProgressText = view.findViewById(R.id.tv_progress_percent);

        downloadProgressDialog = builder.create();
        if (downloadProgressDialog.getWindow() != null) {
            downloadProgressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        downloadProgressDialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadProgressDialog != null && downloadProgressDialog.isShowing()) {
            downloadProgressDialog.dismiss();
        }
    }

    private void syncTestService() {
        AppSettings settings = new AppSettings(this);
        Intent intent = new Intent(this, TestReminderService.class);
        if (settings.isEnableTest()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent);
                } else {
                    startService(intent);
                }
            } catch (Exception e) {
                AppLogger.log("测试服务启动失败: " + e.getMessage());
                settings.setEnableTest(false);
                Toast.makeText(this, "测试模式启动失败，已自动关闭", Toast.LENGTH_LONG).show();
            }
        } else {
            stopService(intent);
        }
    }

    public static void scheduleAllAlarms(Context context) {
        scheduleCheckInAlarms(context);
        AppSettings s = new AppSettings(context);
        if (s.isEnableTiebaAuto()) {
            scheduleTiebaAlarm(context);
        }
    }

    public static void scheduleCheckInAlarms(Context context) {
        AppSettings s = new AppSettings(context);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        if (s.isEnableMorning()) {
            int morningMinute = random.nextInt(30);
            Calendar morningCal = Calendar.getInstance();
            morningCal.set(Calendar.HOUR_OF_DAY, 8);
            morningCal.set(Calendar.MINUTE, morningMinute);
            morningCal.set(Calendar.SECOND, random.nextInt(60));
            if (morningCal.getTimeInMillis() < System.currentTimeMillis()) {
                morningCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            scheduleAlarm(context, alarmManager, CheckInAlarmReceiver.ACTION_MORNING,
                    morningCal.getTimeInMillis(), 0);
            AppLogger.log("今日上班打卡将在 " + formatDelay(morningCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，打卡时间：" + morningCal.get(Calendar.HOUR_OF_DAY) + "点" + morningCal.get(Calendar.MINUTE) + "分" + morningCal.get(Calendar.SECOND) + "秒");
        }

        if (s.isEnableEvening()) {
            int eveningMinute = random.nextInt(6);
            Calendar eveningCal = Calendar.getInstance();
            eveningCal.set(Calendar.HOUR_OF_DAY, 18);
            eveningCal.set(Calendar.MINUTE, eveningMinute);
            eveningCal.set(Calendar.SECOND, random.nextInt(60));
            if (eveningCal.getTimeInMillis() < System.currentTimeMillis()) {
                eveningCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            scheduleAlarm(context, alarmManager, CheckInAlarmReceiver.ACTION_EVENING,
                    eveningCal.getTimeInMillis(), 1);
            AppLogger.log("今日下班打卡将在 " + formatDelay(eveningCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，打卡时间：" + eveningCal.get(Calendar.HOUR_OF_DAY) + "点" + eveningCal.get(Calendar.MINUTE) + "分" + eveningCal.get(Calendar.SECOND) + "秒");
        }

        int[] makeupHours = {19, 20, 21, 22, 23};
        for (int i = 0; i < makeupHours.length; i++) {
            Calendar makeupCal = Calendar.getInstance();
            makeupCal.set(Calendar.HOUR_OF_DAY, makeupHours[i]);
            makeupCal.set(Calendar.MINUTE, 0);
            makeupCal.set(Calendar.SECOND, 0);
            if (makeupCal.getTimeInMillis() < System.currentTimeMillis()) {
                makeupCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            Intent intent = new Intent(context, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_MAKEUP);
            intent.putExtra(CheckInAlarmReceiver.EXTRA_HOUR, makeupHours[i]);
            PendingIntent pi = PendingIntent.getBroadcast(context, 100 + i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            setExactAlarm(alarmManager, makeupCal.getTimeInMillis(), pi);
        }

        Calendar keepAliveCal = Calendar.getInstance();
        keepAliveCal.add(Calendar.MINUTE, 20);
        scheduleAlarm(context, alarmManager, CheckInAlarmReceiver.ACTION_KEEP_ALIVE,
                keepAliveCal.getTimeInMillis(), 2);
    }

    public static void scheduleTiebaAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        int tiebaMinute = random.nextInt(60);
        int tiebaSecond = random.nextInt(60);
        Calendar tiebaCal = Calendar.getInstance();
        tiebaCal.set(Calendar.HOUR_OF_DAY, 7);
        tiebaCal.set(Calendar.MINUTE, tiebaMinute);
        tiebaCal.set(Calendar.SECOND, tiebaSecond);
        if (tiebaCal.getTimeInMillis() < System.currentTimeMillis()) {
            tiebaCal.add(Calendar.DAY_OF_YEAR, 1);
        }
        scheduleAlarm(context, alarmManager, CheckInAlarmReceiver.ACTION_TIEBA_SIGN,
                tiebaCal.getTimeInMillis(), 3);
        AppLogger.log("今日贴吧自动签到将在 " + formatDelay(tiebaCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，签到时间：" + tiebaCal.get(Calendar.HOUR_OF_DAY) + "点" + tiebaCal.get(Calendar.MINUTE) + "分" + tiebaCal.get(Calendar.SECOND) + "秒");
    }

    private static void scheduleAlarm(Context context, AlarmManager alarmManager,
                                       String action, long triggerTime, int requestCode) {
        Intent intent = new Intent(context, CheckInAlarmReceiver.class);
        intent.setAction(action);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setExactAlarm(alarmManager, triggerTime, pendingIntent);
    }

    private static void setExactAlarm(AlarmManager alarmManager, long triggerTime, PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    AppLogger.log(TAG + ": 缺少 SCHEDULE_EXACT_ALARM 权限，跳过设置精确闹钟");
                    return;
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        } catch (SecurityException e) {
            AppLogger.log(TAG + ": 设置闹钟权限被拒绝: " + e.getMessage());
        }
    }

    private static String formatDelay(long millis) {
        if (millis <= 0) return "";
        long hours = millis / 3600000;
        long minutes = (millis % 3600000) / 60000;
        long seconds = (millis % 60000) / 1000;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) sb.append(hours).append("小时");
        if (minutes > 0) sb.append(minutes).append("分");
        if (seconds > 0 || sb.length() == 0) sb.append(seconds).append("秒");
        return sb.toString();
    }

    public static void cancelAllAlarms(Context context) {
        cancelCheckInAlarms(context);
        cancelTiebaAlarm(context);
    }

    public static void cancelCheckInAlarms(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        String[] actions = {
                CheckInAlarmReceiver.ACTION_MORNING,
                CheckInAlarmReceiver.ACTION_EVENING,
                CheckInAlarmReceiver.ACTION_KEEP_ALIVE
        };
        for (int i = 0; i < actions.length; i++) {
            Intent intent = new Intent(context, CheckInAlarmReceiver.class);
            intent.setAction(actions[i]);
            PendingIntent pi = PendingIntent.getBroadcast(context, i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }

        for (int i = 0; i < 5; i++) {
            Intent intent = new Intent(context, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_MAKEUP);
            PendingIntent pi = PendingIntent.getBroadcast(context, 100 + i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }
    }

    public static void cancelTiebaAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, CheckInAlarmReceiver.class);
        intent.setAction(CheckInAlarmReceiver.ACTION_TIEBA_SIGN);
        PendingIntent pi = PendingIntent.getBroadcast(context, 3, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            alarmManager.cancel(pi);
            pi.cancel();
        }
    }
}
