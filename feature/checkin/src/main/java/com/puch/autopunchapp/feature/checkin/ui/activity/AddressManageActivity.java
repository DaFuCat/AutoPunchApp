package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.model.CheckInAddress;
import com.puch.autopunchapp.feature.checkin.util.CheckInSettings;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.UUID;

public class AddressManageActivity extends AppCompatActivity {

    private LinearLayout llAddressContainer;
    private TextView tvAddAddress, tvEmptyAddress;
    private AppSettings settings;
    private CheckInSettings checkInSettings;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_address_manage);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("打卡地址管理");
        }

        settings = new AppSettings(this);
        checkInSettings = new CheckInSettings(this);
        llAddressContainer = findViewById(R.id.ll_address_container);
        tvAddAddress = findViewById(R.id.tv_add_address);
        tvEmptyAddress = findViewById(R.id.tv_empty_address);

        tvAddAddress.setOnClickListener(v -> showAddAddressDialog());
        refreshAddressList();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void refreshAddressList() {
        llAddressContainer.removeAllViews();
        List<CheckInAddress> addresses = checkInSettings.getCheckInAddresses();
        String selectedId = settings.getSelectedAddressId();

        if (addresses.isEmpty()) {
            tvEmptyAddress.setVisibility(View.VISIBLE);
            return;
        }
        tvEmptyAddress.setVisibility(View.GONE);

        for (CheckInAddress addr : addresses) {
            View cardView = getLayoutInflater().inflate(R.layout.item_address_card, llAddressContainer, false);
            cardView.setTag(addr);

            TextView tvName = cardView.findViewById(R.id.tv_address_name);
            TextView tvDetail = cardView.findViewById(R.id.tv_address_detail);
            TextView tvCoords = cardView.findViewById(R.id.tv_address_coords);
            TextView tvDefaultTag = cardView.findViewById(R.id.tv_default_tag);
            TextView tvSetDefault = cardView.findViewById(R.id.tv_set_default);
            TextView tvEdit = cardView.findViewById(R.id.tv_edit_address);
            TextView tvDelete = cardView.findViewById(R.id.tv_delete_address);

            tvName.setText(addr.name);
            tvDetail.setText(addr.address);
            tvCoords.setText(String.format(java.util.Locale.US, "经度：%.6f  纬度：%.6f", addr.longitude, addr.latitude));

            boolean isDefault = addr.id.equals(selectedId);
            tvDefaultTag.setVisibility(isDefault ? View.VISIBLE : View.GONE);
            tvSetDefault.setVisibility(isDefault ? View.GONE : View.VISIBLE);

            tvEdit.setOnClickListener(v -> {
                CheckInAddress a = (CheckInAddress) cardView.getTag();
                showEditAddressDialog(a);
            });

            tvDelete.setOnClickListener(v -> {
                CheckInAddress a = (CheckInAddress) cardView.getTag();
                showDeleteConfirmDialog(a);
            });

            tvSetDefault.setOnClickListener(v -> {
                CheckInAddress a = (CheckInAddress) cardView.getTag();
                settings.setSelectedAddressId(a.id);
                AppLogger.log("已设置默认打卡地址: " + a.name);
                refreshAddressList();
                Toast.makeText(this, getString(R.string.set_default_address_success), Toast.LENGTH_SHORT).show();
            });

            llAddressContainer.addView(cardView);
        }
    }

    private void showDeleteConfirmDialog(CheckInAddress addr) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_title_delete_address))
                .setMessage(getString(R.string.dialog_message_delete_address, addr.name))
                .setPositiveButton(getString(R.string.dialog_button_delete), (dialog, which) -> {
                    List<CheckInAddress> addresses = checkInSettings.getCheckInAddresses();
                    addresses.removeIf(a -> a.id.equals(addr.id));
                    checkInSettings.setCheckInAddresses(addresses);
                    if (addr.id.equals(settings.getSelectedAddressId())) {
                        settings.setSelectedAddressId("");
                    }
                    refreshAddressList();
                    AppLogger.log("已删除打卡地址: " + addr.name);
                    Toast.makeText(this, getString(R.string.address_deleted), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(getString(R.string.dialog_button_cancel), null)
                .show();
    }

    private void showEditAddressDialog(CheckInAddress addr) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_address, null);
        EditText etName = dialogView.findViewById(R.id.et_address_name);
        EditText etDetail = dialogView.findViewById(R.id.et_address_detail);
        Button btnAutoLocation = dialogView.findViewById(R.id.btn_auto_location);
        TextView tvLongitude = dialogView.findViewById(R.id.tv_longitude);
        TextView tvLatitude = dialogView.findViewById(R.id.tv_latitude);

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
                .setTitle(getString(R.string.dialog_title_edit_address))
                .setView(dialogView)
                .setPositiveButton(getString(R.string.dialog_button_save), null)
                .setNegativeButton(getString(R.string.dialog_button_cancel), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String detail = etDetail.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(this, getString(R.string.please_input_address_name), Toast.LENGTH_SHORT).show();
                    return;
                }
                if (detail.isEmpty()) {
                    Toast.makeText(this, getString(R.string.please_input_address_detail), Toast.LENGTH_SHORT).show();
                    return;
                }

                addr.name = name;
                addr.address = detail;
                addr.longitude = capturedLng[0];
                addr.latitude = capturedLat[0];

                List<CheckInAddress> addresses = checkInSettings.getCheckInAddresses();
                for (int i = 0; i < addresses.size(); i++) {
                    if (addresses.get(i).id.equals(addr.id)) {
                        addresses.set(i, addr);
                        break;
                    }
                }
                checkInSettings.setCheckInAddresses(addresses);

                refreshAddressList();
                AppLogger.log("已编辑打卡地址: " + name);
                Toast.makeText(this, getString(R.string.address_updated), Toast.LENGTH_SHORT).show();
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
        TextView tvLongitude = dialogView.findViewById(R.id.tv_longitude);
        TextView tvLatitude = dialogView.findViewById(R.id.tv_latitude);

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
                .setTitle(getString(R.string.dialog_title_add_address))
                .setView(dialogView)
                .setPositiveButton(getString(R.string.dialog_button_save), null)
                .setNegativeButton(getString(R.string.dialog_button_cancel), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String detail = etDetail.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(this, getString(R.string.please_input_address_name), Toast.LENGTH_SHORT).show();
                    return;
                }
                if (detail.isEmpty()) {
                    Toast.makeText(this, getString(R.string.please_input_address_detail), Toast.LENGTH_SHORT).show();
                    return;
                }
                if (capturedLng[0] == 0 && capturedLat[0] == 0) {
                    Toast.makeText(this, getString(R.string.please_get_location), Toast.LENGTH_SHORT).show();
                    return;
                }

                CheckInAddress newAddr = new CheckInAddress();
                newAddr.id = UUID.randomUUID().toString();
                newAddr.name = name;
                newAddr.address = detail;
                newAddr.longitude = capturedLng[0];
                newAddr.latitude = capturedLat[0];

                List<CheckInAddress> addresses = checkInSettings.getCheckInAddresses();
                addresses.add(newAddr);
                checkInSettings.setCheckInAddresses(addresses);
                settings.setSelectedAddressId(newAddr.id);

                refreshAddressList();
                AppLogger.log("已添加打卡地址: " + name);
                Toast.makeText(this, getString(R.string.address_added), Toast.LENGTH_SHORT).show();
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
                Toast.makeText(this, getString(R.string.permission_granted_retry_location), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, getString(R.string.location_permission_required), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void fetchCurrentLocation(LocationCallback callback) {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (locationManager == null) {
            Toast.makeText(this, getString(R.string.location_service_unavailable), Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, getString(R.string.getting_location), Toast.LENGTH_SHORT).show();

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
                    runOnUiThread(() -> Toast.makeText(AddressManageActivity.this,
                            getString(R.string.get_location_failed), Toast.LENGTH_SHORT).show());
                }
            }, 10000);

        } catch (SecurityException e) {
            Toast.makeText(this, getString(R.string.location_permission_denied), Toast.LENGTH_SHORT).show();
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
