package com.puch.autopunchapp.app;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.settings.ui.fragment.SettingsFragment;
import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.base.FeatureRegistry;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.system.receiver.UpdateDownloadReceiver;
import com.puch.autopunchapp.system.service.TestReminderService;
import com.puch.autopunchapp.core.network.UpdateChecker;
import com.puch.autopunchapp.core.network.UpdateDownloader;
import com.puch.autopunchapp.core.network.UpdateInfo;
import com.puch.autopunchapp.core.permission.AutomationPermissionActivity;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.puch.autopunchapp.core.ui.ThemedActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import io.noties.markwon.Markwon;

import java.io.File;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends ThemedActivity {
    private static final String TAG = "MainActivity";
    private static final String TAG_SETTINGS = "settings";
    private static final String TAG_FEATURE_PREFIX = "feature:";
    public static final int NAV_ID_SETTINGS = 9001;
    public static final String EXTRA_START_TAB = "extra_start_tab";

    private SettingsFragment settingsFragment;
    private Fragment activeFragment;
    private final Map<String, Fragment> featureFragments = new LinkedHashMap<>();
    private final Map<String, AutoFeature> activeFeatures = new LinkedHashMap<>();
    private AlertDialog downloadProgressDialog;
    private ProgressBar downloadProgressBar;
    private TextView downloadProgressText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        android.util.Log.d(TAG, "onCreate start");
        setContentView(R.layout.activity_main);
        android.util.Log.d(TAG, "setContentView done");

        initFragments(savedInstanceState);
        android.util.Log.d(TAG, "initFragments done, activeFragment=" + (activeFragment != null ? activeFragment.getClass().getSimpleName() : "null"));
        initBottomNavigation();
        if (savedInstanceState == null) {
            openRequestedStartTab();
        }
        android.util.Log.d(TAG, "initBottomNavigation done");
        if (savedInstanceState == null) {
            checkForUpdate();
        }
        android.util.Log.d(TAG, "onCreate end");
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncTestService();
        // 幂等补预约：权限授权、应用被强行停止后重新打开等场景都能恢复计划。
        AlarmScheduler.rescheduleEnabledTasks(this);
        refreshAutomationPermissionUi();
        refreshModuleUi();
    }

    private void refreshAutomationPermissionUi() {
        View warning = findViewById(R.id.layout_permission_warning);
        if (warning == null) return;
        boolean needPermission = AlarmScheduler.hasEnabledAutoTasks(this)
                && !TaskPermissionHelper.areAllPermissionsGranted(this);
        if (!needPermission) {
            warning.setVisibility(View.GONE);
            return;
        }
        TextView warningText = findViewById(R.id.tv_permission_warning);
        warningText.setText(getString(R.string.automation_permissions_warning,
                TaskPermissionHelper.getMissingPermissionText(this)));
        warning.setOnClickListener(v -> startActivity(new Intent(this, AutomationPermissionActivity.class)));
        warning.setVisibility(View.VISIBLE);
    }

    private void initFragments(Bundle savedInstanceState) {
        android.util.Log.d(TAG, "initFragments start, features count=" + FeatureRegistry.getFeatures().size());
        FragmentManager fragmentManager = getSupportFragmentManager();
        androidx.fragment.app.FragmentTransaction transaction = fragmentManager.beginTransaction();

        Fragment restoredSettings = fragmentManager.findFragmentByTag(TAG_SETTINGS);
        if (restoredSettings instanceof SettingsFragment) {
            settingsFragment = (SettingsFragment) restoredSettings;
        } else {
            settingsFragment = new SettingsFragment();
            transaction.add(R.id.fragment_container, settingsFragment, TAG_SETTINGS).hide(settingsFragment);
        }
        android.util.Log.d(TAG, "SettingsFragment attached");

        for (AutoFeature feature : FeatureRegistry.getFeatures()) {
            boolean enabled = feature.isEnabled(this);
            android.util.Log.d(TAG, "feature=" + feature.getFeatureId() + ", enabled=" + enabled);
            if (!enabled) {
                continue;
            }
            String tag = TAG_FEATURE_PREFIX + feature.getFeatureId();
            Fragment fragment = fragmentManager.findFragmentByTag(tag);
            if (fragment == null) {
                fragment = feature.createFragment();
                transaction.add(R.id.fragment_container, fragment, tag).hide(fragment);
            }
            featureFragments.put(feature.getFeatureId(), fragment);
            activeFeatures.put(feature.getFeatureId(), feature);
        }

        if (savedInstanceState != null) {
            // Activity 重建（主题切换或系统回收）后，FragmentManager 已恢复实例及显隐状态。
            removeDisabledRestoredFeatures(fragmentManager, transaction);
            activeFragment = findVisibleFragment();
        }

        if (activeFragment == null) {
            if (!featureFragments.isEmpty()) {
                String firstId = featureFragments.keySet().iterator().next();
                transaction.show(featureFragments.get(firstId));
                activeFragment = featureFragments.get(firstId);
                android.util.Log.d(TAG, "showing first feature fragment=" + firstId);
            } else {
                transaction.show(settingsFragment);
                activeFragment = settingsFragment;
                android.util.Log.d(TAG, "showing SettingsFragment (no features enabled)");
            }
        }

        transaction.commitAllowingStateLoss();
        android.util.Log.d(TAG, "initFragments commit done");
    }

    private void removeDisabledRestoredFeatures(FragmentManager fragmentManager,
                                                androidx.fragment.app.FragmentTransaction transaction) {
        for (Fragment fragment : fragmentManager.getFragments()) {
            String tag = fragment.getTag();
            if (tag == null || !tag.startsWith(TAG_FEATURE_PREFIX)) {
                continue;
            }
            String featureId = tag.substring(TAG_FEATURE_PREFIX.length());
            AutoFeature feature = FeatureRegistry.findById(featureId);
            if (feature == null || !feature.isEnabled(this)) {
                transaction.remove(fragment);
            }
        }
    }

    private Fragment findVisibleFragment() {
        for (Fragment fragment : featureFragments.values()) {
            if (!fragment.isHidden()) {
                return fragment;
            }
        }
        if (settingsFragment != null && !settingsFragment.isHidden()) {
            return settingsFragment;
        }
        return null;
    }

    private void initBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        Menu menu = bottomNav.getMenu();
        menu.clear();

        for (AutoFeature feature : FeatureRegistry.getFeatures()) {
            if (feature.isEnabled(this)) {
                menu.add(Menu.NONE, feature.getNavItemId(), feature.getNavOrder(), feature.getFeatureTitle())
                        .setIcon(feature.getNavIconResId());
            }
        }

        menu.add(Menu.NONE, NAV_ID_SETTINGS, 999, "设置")
                .setIcon(com.puch.autopunchapp.core.R.drawable.ic_mist_settings);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == NAV_ID_SETTINGS) {
                switchFragment(settingsFragment);
            } else {
                for (AutoFeature feature : FeatureRegistry.getFeatures()) {
                    if (feature.getNavItemId() == id) {
                        Fragment fragment = featureFragments.get(feature.getFeatureId());
                        if (fragment != null) {
                            switchFragment(fragment);
                        }
                        break;
                    }
                }
            }
            return true;
        });

        syncBottomNavSelection(bottomNav);
    }

    private void syncBottomNavSelection(BottomNavigationView bottomNav) {
        if (activeFragment == settingsFragment) {
            bottomNav.setSelectedItemId(NAV_ID_SETTINGS);
        } else if (activeFragment != null) {
            for (AutoFeature feature : FeatureRegistry.getFeatures()) {
                if (feature.isEnabled(this)) {
                    Fragment fragment = featureFragments.get(feature.getFeatureId());
                    if (fragment == activeFragment) {
                        bottomNav.setSelectedItemId(feature.getNavItemId());
                        break;
                    }
                }
            }
        }
    }

    private void openRequestedStartTab() {
        int requestedTab = getIntent().getIntExtra(EXTRA_START_TAB, -1);
        if (requestedTab == NAV_ID_SETTINGS) {
            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            bottomNav.setSelectedItemId(NAV_ID_SETTINGS);
        }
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
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        Menu menu = bottomNav.getMenu();
        menu.clear();

        androidx.fragment.app.FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        Iterator<Map.Entry<String, Fragment>> it = featureFragments.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Fragment> entry = it.next();
            AutoFeature feature = FeatureRegistry.findById(entry.getKey());
            if (feature != null && !feature.isEnabled(this)) {
                transaction.remove(entry.getValue());
                it.remove();
                activeFeatures.remove(entry.getKey());
            }
        }

        for (AutoFeature feature : FeatureRegistry.getFeatures()) {
            if (feature.isEnabled(this) && !featureFragments.containsKey(feature.getFeatureId())) {
                Fragment fragment = feature.createFragment();
                featureFragments.put(feature.getFeatureId(), fragment);
                activeFeatures.put(feature.getFeatureId(), feature);
                transaction.add(R.id.fragment_container, fragment,
                        TAG_FEATURE_PREFIX + feature.getFeatureId()).hide(fragment);
            }

            if (feature.isEnabled(this)) {
                menu.add(Menu.NONE, feature.getNavItemId(), feature.getNavOrder(), feature.getFeatureTitle())
                        .setIcon(feature.getNavIconResId());
            }
        }

        menu.add(Menu.NONE, NAV_ID_SETTINGS, 999, "设置")
                .setIcon(com.puch.autopunchapp.core.R.drawable.ic_mist_settings);

        if (!featureFragments.isEmpty()) {
            String firstId = featureFragments.keySet().iterator().next();
            Fragment firstFragment = featureFragments.get(firstId);
            if (activeFragment == null || (!featureFragments.containsValue(activeFragment) && activeFragment != settingsFragment)) {
                if (activeFragment != null) {
                    transaction.hide(activeFragment);
                }
                transaction.show(firstFragment);
                activeFragment = firstFragment;
                bottomNav.setSelectedItemId(activeFeatures.get(firstId).getNavItemId());
            } else {
                syncBottomNavSelection(bottomNav);
            }
        } else {
            if (activeFragment != null) {
                transaction.hide(activeFragment);
            }
            transaction.show(settingsFragment);
            activeFragment = settingsFragment;
            bottomNav.setSelectedItemId(NAV_ID_SETTINGS);
        }

        transaction.commitAllowingStateLoss();
    }

    public void refreshModuleVisibility() {
        Map<String, Boolean> before = new HashMap<>();
        for (AutoFeature feature : FeatureRegistry.getFeatures()) {
            before.put(feature.getFeatureId(), featureFragments.containsKey(feature.getFeatureId()));
        }

        refreshModuleUi();

        for (AutoFeature feature : FeatureRegistry.getFeatures()) {
            boolean wasEnabled = Boolean.TRUE.equals(before.get(feature.getFeatureId()));
            boolean isEnabled = feature.isEnabled(this);
            if (isEnabled && !wasEnabled) {
                feature.onModuleEnabled(this);
                AppLogger.log(TAG + ": " + feature.getFeatureTitle() + "模块已开启，恢复后台闹钟");
            } else if (!isEnabled && wasEnabled) {
                feature.onModuleDisabled(this);
                AppLogger.log(TAG + ": " + feature.getFeatureTitle() + "模块已关闭，取消后台闹钟");
            }
        }
    }

    private void checkForUpdate() {
        new Thread(() -> {
            try {
                String currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                UpdateChecker checker = new UpdateChecker();
                boolean includePrereleases = new AppSettings(this).isReceivePreviewUpdates();
                UpdateInfo info = checker.checkForUpdate(currentVersion, includePrereleases);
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

        tvVersion.setText(getString(R.string.new_version_format, info.getVersionName()));
        Markwon markwon = Markwon.create(this);
        markwon.setMarkdown(tvChangelog, info.getChangelog());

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
                            downloadProgressText.setText(R.string.downloading);
                        }
                    });
                }

                @Override
                public void onSuccess(File apkFile) {
                    runOnUiThread(() -> {
                        if (downloadProgressDialog != null && downloadProgressDialog.isShowing()) {
                            downloadProgressDialog.dismiss();
                        }
                        Toast.makeText(MainActivity.this, getString(R.string.download_complete_installing), Toast.LENGTH_SHORT).show();
                        UpdateDownloadReceiver.installApk(MainActivity.this, apkFile);
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        if (downloadProgressDialog != null && downloadProgressDialog.isShowing()) {
                            downloadProgressDialog.dismiss();
                        }
                        Toast.makeText(MainActivity.this, getString(R.string.download_failed, error), Toast.LENGTH_LONG).show();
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
                Toast.makeText(this, getString(R.string.test_mode_start_failed), Toast.LENGTH_LONG).show();
            }
        } else {
            stopService(intent);
        }
    }

}
