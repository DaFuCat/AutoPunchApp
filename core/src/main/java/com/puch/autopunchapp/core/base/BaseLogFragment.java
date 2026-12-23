package com.puch.autopunchapp.core.base;

import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 带日志刷新和时间更新的 Fragment 基类
 * 提取 CheckInFragment 和 TiebaSignFragment 中的公共逻辑
 */
public abstract class BaseLogFragment extends Fragment {

    protected ScrollView svLogs;
    protected TextView tvLogs;
    protected int lastLogCount = 0;

    protected final Handler logHandler = new Handler(Looper.getMainLooper());
    protected Runnable logRunnable;
    protected final Handler timeHandler = new Handler(Looper.getMainLooper());
    protected Runnable timeRunnable;

    /**
     * 子类在 onViewCreated 中调用此方法初始化日志相关视图
     */
    protected void initLogViews(View view, int scrollViewId, int textViewId) {
        svLogs = view.findViewById(scrollViewId);
        tvLogs = view.findViewById(textViewId);
        startLogUpdater();
    }

    /**
     * 根据设置决定是否初始化日志视图。
     * 若设置中关闭了日志面板，则隐藏日志卡片且不启动刷新器。
     */
    protected void initLogViewsIfEnabled(View view, int scrollViewId, int textViewId, int logCardId) {
        AppSettings settings = new AppSettings(requireContext());
        View logCard = view.findViewById(logCardId);
        if (!settings.isShowLogPanel()) {
            if (logCard != null) {
                logCard.setVisibility(View.GONE);
            }
            return;
        }
        initLogViews(view, scrollViewId, textViewId);
    }

    /**
     * 启动时间更新器，在指定 TextView 上显示当前时间
     */
    protected void startTimeUpdater(TextView targetView, String prefix) {
        if (timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        timeRunnable = new Runnable() {
            @Override
            public void run() {
                String timeStr = sdf.format(new Date());
                targetView.setText(prefix + "\n" + timeStr);
                timeHandler.postDelayed(this, 1000);
            }
        };
        timeHandler.post(timeRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (logHandler != null && logRunnable != null) {
            logHandler.removeCallbacks(logRunnable);
        }
        if (timeHandler != null && timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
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
}
