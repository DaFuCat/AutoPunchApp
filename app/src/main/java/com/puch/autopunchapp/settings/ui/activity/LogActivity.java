package com.puch.autopunchapp.settings.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.LogExporter;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.widget.NestedScrollView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class LogActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_EXPORT_LOG = 100;

    private NestedScrollView svLogs;
    private TextView tvLogs;
    private int lastLogCount = 0;

    private final Handler logHandler = new Handler(Looper.getMainLooper());
    private Runnable logRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("全局日志");
        }

        svLogs = findViewById(R.id.sv_logs);
        tvLogs = findViewById(R.id.tv_logs);

        findViewById(R.id.btn_clear_logs).setOnClickListener(v -> {
            AppLogger.clear();
            lastLogCount = 0;
            tvLogs.setText("");
            Toast.makeText(this, "日志已清除", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_export_log).setOnClickListener(v -> exportLogs());

        startLogUpdater();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (logHandler != null && logRunnable != null) {
            logHandler.removeCallbacks(logRunnable);
        }
    }

    private void startLogUpdater() {
        logRunnable = new Runnable() {
            @Override
            public void run() {
                List<String> logs = AppLogger.getLogs();
                StringBuilder sb = new StringBuilder();
                for (String log : logs) {
                    sb.append(log).append("\n");
                }
                tvLogs.setText(sb.toString());
                if (logs.size() > lastLogCount) {
                    lastLogCount = logs.size();
                    svLogs.post(() -> svLogs.fullScroll(View.FOCUS_DOWN));
                }
                logHandler.postDelayed(this, 2000);
            }
        };
        logHandler.post(logRunnable);
    }

    private void exportLogs() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_CODE_EXPORT_LOG);
                return;
            }
        }
        doExport();
    }

    private void doExport() {
        String result = LogExporter.export(this);
        if (result != null) {
            Toast.makeText(this, "日志已导出: " + result, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "日志导出失败，日志为空", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_EXPORT_LOG) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                doExport();
            } else {
                Toast.makeText(this, "需要存储权限才能导出日志", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
