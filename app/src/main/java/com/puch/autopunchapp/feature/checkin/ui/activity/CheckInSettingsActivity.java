package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.system.receiver.CheckInAlarmReceiver;
import com.puch.autopunchapp.system.service.TestReminderService;
import com.puch.autopunchapp.feature.checkin.service.AuthService;
import com.puch.autopunchapp.feature.checkin.service.RecordService;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.app.MainActivity;
import com.puch.autopunchapp.feature.checkin.model.CheckInAddress;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.UUID;

public class CheckInSettingsActivity extends AppCompatActivity {

    private EditText etUsername, etPassword, etBaiduApiKey, etBaiduSecretKey, etDeviceId;
    private CheckBox cbMorning, cbEvening, cbTest, cbSimulate;
    private Button btnSave, btnStart, btnStop, btnFetchDeviceId;
    private RadioGroup rgAddressList;
    private Button btnAddAddress, btnEditAddress, btnDeleteAddress;
    private AppSettings settings;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("打卡设置");
        }

        settings = new AppSettings(this);
        initViews();
        loadSettings();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        etBaiduApiKey = findViewById(R.id.et_baidu_api_key);
        etBaiduSecretKey = findViewById(R.id.et_baidu_secret_key);
        etDeviceId = findViewById(R.id.et_device_id);
        cbMorning = findViewById(R.id.cb_morning);
        cbEvening = findViewById(R.id.cb_evening);
        cbTest = findViewById(R.id.cb_test);
        cbSimulate = findViewById(R.id.cb_simulate);
        btnSave = findViewById(R.id.btn_save);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        btnFetchDeviceId = findViewById(R.id.btn_fetch_device_id);

        rgAddressList = findViewById(R.id.rg_address_list);
        btnAddAddress = findViewById(R.id.btn_add_address);
        btnEditAddress = findViewById(R.id.btn_edit_address);
        btnDeleteAddress = findViewById(R.id.btn_delete_address);

        btnSave.setOnClickListener(v -> saveSettings());
        btnFetchDeviceId.setOnClickListener(v -> fetchDeviceIdFromRecord());
        btnAddAddress.setOnClickListener(v -> showAddAddressDialog());
        btnEditAddress.setOnClickListener(v -> onEditAddress());
        btnDeleteAddress.setOnClickListener(v -> onDeleteAddress());

        btnStart.setOnClickListener(v -> {
            MainActivity.scheduleCheckInAlarms(this);
            AppLogger.log("自动打卡服务启动");
            Toast.makeText(this, "打卡服务已启动", Toast.LENGTH_SHORT).show();
        });

        btnStop.setOnClickListener(v -> {
            MainActivity.cancelCheckInAlarms(this);
            AppLogger.log("自动打卡服务停止");
            Toast.makeText(this, "打卡服务已停止", Toast.LENGTH_SHORT).show();
        });
        cbTest.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableTest(isChecked);
            if (isChecked) {
                Toast.makeText(this, "测试模式已保存", Toast.LENGTH_SHORT).show();
            } else {
                stopTest();
            }
        });
        cbSimulate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableSimulate(isChecked);
            if (isChecked) {
                scheduleSimulateAlarms();
            } else {
                cancelSimulateAlarms();
            }
        });
    }

    private void loadSettings() {
        etUsername.setText(settings.getUsername());
        etPassword.setText(settings.getPassword());
        etBaiduApiKey.setText(settings.getBaiduApiKey());
        etBaiduSecretKey.setText(settings.getBaiduSecretKey());
        etDeviceId.setText(settings.getDeviceId());
        cbMorning.setChecked(settings.isEnableMorning());
        cbEvening.setChecked(settings.isEnableEvening());
        cbTest.setChecked(settings.isEnableTest());
        cbSimulate.setChecked(settings.isEnableSimulate());
        refreshAddressList();
        AppLogger.log("打卡配置加载完成");
    }

    private void saveSettings() {
        settings.setUsername(etUsername.getText().toString().trim());
        settings.setPassword(etPassword.getText().toString().trim());
        settings.setBaiduApiKey(etBaiduApiKey.getText().toString().trim());
        settings.setBaiduSecretKey(etBaiduSecretKey.getText().toString().trim());
        settings.setDeviceId(etDeviceId.getText().toString().trim());
        settings.setEnableMorning(cbMorning.isChecked());
        settings.setEnableEvening(cbEvening.isChecked());
        settings.setEnableTest(cbTest.isChecked());
        settings.setEnableSimulate(cbSimulate.isChecked());
        AppLogger.log("打卡配置已保存");
        Toast.makeText(this, "打卡配置已保存", Toast.LENGTH_SHORT).show();
    }

    private void stopTest() {
        Intent intent = new Intent(this, TestReminderService.class);
        stopService(intent);
        AppLogger.log("测试模式已停止");
    }

    private void scheduleSimulateAlarms() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        long baseTime = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            long triggerTime = baseTime + (i * 3000);
            Intent intent = new Intent(this, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_SIMULATE);
            PendingIntent pi = PendingIntent.getBroadcast(this, 200 + i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            }
        }
        AppLogger.log("已设置4个模拟打卡闹钟，每3秒触发一次");
        Toast.makeText(this, "模拟打卡已设置，共4次", Toast.LENGTH_SHORT).show();
    }

    private void cancelSimulateAlarms() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        for (int i = 0; i < 4; i++) {
            Intent intent = new Intent(this, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_SIMULATE);
            PendingIntent pi = PendingIntent.getBroadcast(this, 200 + i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }
        AppLogger.log("已取消模拟打卡闹钟");
    }

    private void fetchDeviceIdFromRecord() {
        Toast.makeText(this, "正在获取设备ID...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            ApiClient apiClient = new ApiClient();
            AuthService authService = new AuthService(this, apiClient, settings);
            RecordService recordService = new RecordService(this, apiClient, settings, authService);
            String deviceId = recordService.fetchLatestDeviceId();

            runOnUiThread(() -> {
                if (deviceId != null && !deviceId.isEmpty()) {
                    etDeviceId.setText(deviceId);
                    AppLogger.log("已从打卡记录获取设备ID: " + deviceId);
                    Toast.makeText(this, "获取成功", Toast.LENGTH_SHORT).show();
                } else {
                    AppLogger.log("获取设备ID失败：打卡记录中未找到设备ID");
                    Toast.makeText(this, "获取失败：未找到设备ID，请检查登录状态或手动输入", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    // ==================== 地址管理 ====================

    private void refreshAddressList() {
        rgAddressList.setOnCheckedChangeListener(null);
        rgAddressList.removeAllViews();

        List<CheckInAddress> addresses = settings.getCheckInAddresses();
        String selectedId = settings.getSelectedAddressId();

        for (CheckInAddress addr : addresses) {
            RadioButton rb = new RadioButton(this);
            rb.setId(addr.id.hashCode());
            rb.setText(addr.name + "\n" + addr.address);
            rb.setChecked(addr.id.equals(selectedId));

            rgAddressList.addView(rb);
        }

        rgAddressList.setOnCheckedChangeListener((group, checkedId) -> {
            for (CheckInAddress addr : addresses) {
                if (addr.id.hashCode() == checkedId) {
                    settings.setSelectedAddressId(addr.id);
                    AppLogger.log("已选择打卡地址: " + addr.name);
                    break;
                }
            }
        });
    }

    private void onEditAddress() {
        CheckInAddress selected = getSelectedAddress();
        if (selected == null) {
            Toast.makeText(this, "请先选择一个地址", Toast.LENGTH_SHORT).show();
            return;
        }
        showEditAddressDialog(selected);
    }

    private void onDeleteAddress() {
        CheckInAddress selected = getSelectedAddress();
        if (selected == null) {
            Toast.makeText(this, "请先选择一个地址", Toast.LENGTH_SHORT).show();
            return;
        }
        showDeleteConfirmDialog(selected);
    }

    private CheckInAddress getSelectedAddress() {
        String selectedId = settings.getSelectedAddressId();
        if (selectedId.isEmpty()) return null;
        for (CheckInAddress a : settings.getCheckInAddresses()) {
            if (selectedId.equals(a.id)) {
                return a;
            }
        }
        return null;
    }

    private void showDeleteConfirmDialog(CheckInAddress addr) {
        new AlertDialog.Builder(this)
                .setTitle("删除地址")
                .setMessage("确定要删除 \"" + addr.name + "\" 吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    List<CheckInAddress> addresses = settings.getCheckInAddresses();
                    addresses.removeIf(a -> a.id.equals(addr.id));
                    settings.setCheckInAddresses(addresses);
                    if (addr.id.equals(settings.getSelectedAddressId())) {
                        settings.setSelectedAddressId("");
                    }
                    refreshAddressList();
                    AppLogger.log("已删除打卡地址: " + addr.name);
                    Toast.makeText(this, "地址已删除", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showEditAddressDialog(CheckInAddress addr) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_address, null);
        EditText etName = dialogView.findViewById(R.id.et_address_name);
        EditText etDetail = dialogView.findViewById(R.id.et_address_detail);
        Button btnAutoLocation = dialogView.findViewById(R.id.btn_auto_location);
        android.widget.TextView tvLongitude = dialogView.findViewById(R.id.tv_longitude);
        android.widget.TextView tvLatitude = dialogView.findViewById(R.id.tv_latitude);

        etName.setText(addr.name);
        etDetail.setText(addr.address);
        tvLongitude.setText(String.format(java.util.Locale.US, "%.6f", addr.longitude));
        tvLatitude.setText(String.format(java.util.Locale.US, "%.6f", addr.latitude));

        final double[] capturedLng = {addr.longitude};
        final double[] capturedLat = {addr.latitude};

        btnAutoLocation.setOnClickListener(v -> {
            if (checkLocationPermission()) {
                fetchCurrentLocation((loc, address) -> {
                    etDetail.setText(address);
                    capturedLng[0] = loc.getLongitude();
                    capturedLat[0] = loc.getLatitude();
                    tvLongitude.setText(String.format(java.util.Locale.US, "%.6f", capturedLng[0]));
                    tvLatitude.setText(String.format(java.util.Locale.US, "%.6f", capturedLat[0]));
                });
            } else {
                requestLocationPermission();
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("编辑打卡地址")
                .setView(dialogView)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String detail = etDetail.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(this, "请输入地址名称", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (detail.isEmpty()) {
                    Toast.makeText(this, "请输入详细地址", Toast.LENGTH_SHORT).show();
                    return;
                }

                addr.name = name;
                addr.address = detail;
                addr.longitude = capturedLng[0];
                addr.latitude = capturedLat[0];

                List<CheckInAddress> addresses = settings.getCheckInAddresses();
                for (int i = 0; i < addresses.size(); i++) {
                    if (addresses.get(i).id.equals(addr.id)) {
                        addresses.set(i, addr);
                        break;
                    }
                }
                settings.setCheckInAddresses(addresses);

                refreshAddressList();
                AppLogger.log("已编辑打卡地址: " + name);
                Toast.makeText(this, "地址已更新", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void showAddAddressDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_address, null);
        EditText etName = dialogView.findViewById(R.id.et_address_name);
        EditText etDetail = dialogView.findViewById(R.id.et_address_detail);
        Button btnAutoLocation = dialogView.findViewById(R.id.btn_auto_location);
        android.widget.TextView tvLongitude = dialogView.findViewById(R.id.tv_longitude);
        android.widget.TextView tvLatitude = dialogView.findViewById(R.id.tv_latitude);

        final double[] capturedLng = {0};
        final double[] capturedLat = {0};

        btnAutoLocation.setOnClickListener(v -> {
            if (checkLocationPermission()) {
                fetchCurrentLocation((loc, address) -> {
                    etDetail.setText(address);
                    capturedLng[0] = loc.getLongitude();
                    capturedLat[0] = loc.getLatitude();
                    tvLongitude.setText(String.format(java.util.Locale.US, "%.6f", capturedLng[0]));
                    tvLatitude.setText(String.format(java.util.Locale.US, "%.6f", capturedLat[0]));
                });
            } else {
                requestLocationPermission();
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("添加打卡地址")
                .setView(dialogView)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String detail = etDetail.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(this, "请输入地址名称", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (detail.isEmpty()) {
                    Toast.makeText(this, "请输入详细地址", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (capturedLng[0] == 0 && capturedLat[0] == 0) {
                    Toast.makeText(this, "请获取位置坐标", Toast.LENGTH_SHORT).show();
                    return;
                }

                CheckInAddress newAddr = new CheckInAddress();
                newAddr.id = UUID.randomUUID().toString();
                newAddr.name = name;
                newAddr.address = detail;
                newAddr.longitude = capturedLng[0];
                newAddr.latitude = capturedLat[0];

                List<CheckInAddress> addresses = settings.getCheckInAddresses();
                addresses.add(newAddr);
                settings.setCheckInAddresses(addresses);
                settings.setSelectedAddressId(newAddr.id);

                refreshAddressList();
                AppLogger.log("已添加打卡地址: " + name);
                Toast.makeText(this, "地址已添加", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private boolean checkLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "权限已授予，请重新点击获取位置", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "需要定位权限才能获取当前位置", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void fetchCurrentLocation(LocationCallback callback) {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            Toast.makeText(this, "定位服务不可用", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "正在获取位置...", Toast.LENGTH_SHORT).show();

        try {
            LocationListener listener = new LocationListener() {
                private boolean delivered = false;

                @Override
                public void onLocationChanged(Location location) {
                    if (delivered) return;
                    delivered = true;
                    try {
                        locationManager.removeUpdates(this);
                    } catch (Exception ignored) {
                    }

                    String addressText = resolveAddress(location);
                    runOnUiThread(() -> callback.onLocationReceived(location, addressText));
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                }
            };

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, listener, null);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, null);
            }

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    locationManager.removeUpdates(listener);
                } catch (Exception ignored) {
                }
                Location lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (lastKnown == null) {
                    lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }
                if (lastKnown != null) {
                    String addressText = resolveAddress(lastKnown);
                    final Location finalLocation = lastKnown;
                    final String finalAddress = addressText;
                    runOnUiThread(() -> callback.onLocationReceived(finalLocation, finalAddress));
                } else {
                    runOnUiThread(() -> Toast.makeText(CheckInSettingsActivity.this,
                            "获取位置失败，请检查GPS或网络", Toast.LENGTH_SHORT).show());
                }
            }, 10000);

        } catch (SecurityException e) {
            Toast.makeText(this, "定位权限不足", Toast.LENGTH_SHORT).show();
        }
    }

    private String resolveAddress(Location location) {
        try {
            Geocoder geocoder = new Geocoder(this);
            List<Address> addresses = geocoder.getFromLocation(
                    location.getLatitude(), location.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                return addr.getAddressLine(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    interface LocationCallback {
        void onLocationReceived(Location location, String address);
    }
}
