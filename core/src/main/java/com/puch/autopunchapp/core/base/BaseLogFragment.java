package com.puch.autopunchapp.core.base;

import com.puch.autopunchapp.core.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.ImageView;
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

    private View logPanelRoot;
    private int logPanelScrollViewId;
    private int logPanelTextViewId;
    private int logPanelCardId;
    private int logPanelHeaderId;
    private int logPanelBodyId;
    private int logPanelChevronId;
    private boolean logPanelStreaming;
    private boolean logPanelHeaderBound;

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
     * 初始化可折叠的紧凑日志入口。日志开关关闭时整张卡片隐藏；
     * 开启时只显示入口行，用户点击后再展开实时日志内容。
     */
    protected void initLogViewsIfEnabled(View view, int scrollViewId, int textViewId, int logCardId,
                                         int headerId, int bodyId, int chevronId) {
        logPanelRoot = view;
        logPanelScrollViewId = scrollViewId;
        logPanelTextViewId = textViewId;
        logPanelCardId = logCardId;
        logPanelHeaderId = headerId;
        logPanelBodyId = bodyId;
        logPanelChevronId = chevronId;
        refreshLogPanel();
    }

    /**
     * 在页面重新显示时重新读取日志面板开关，使设置切换无需重启应用。
     */
    protected void refreshLogPanel() {
        if (logPanelRoot == null || getContext() == null) {
            return;
        }
        AppSettings settings = new AppSettings(requireContext());
        View logCard = logPanelRoot.findViewById(logPanelCardId);
        boolean show = settings.isShowLogPanel();
        if (logCard != null) {
            logCard.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (!show) {
            stopLogUpdater();
            return;
        }
        if (svLogs == null || tvLogs == null) {
            svLogs = logPanelRoot.findViewById(logPanelScrollViewId);
            tvLogs = logPanelRoot.findViewById(logPanelTextViewId);
        }
        if (!logPanelStreaming) {
            startLogUpdater();
            logPanelStreaming = true;
        }
        bindLogHeader();
    }

    private void bindLogHeader() {
        if (logPanelHeaderBound || logPanelRoot == null) {
            return;
        }
        View header = logPanelRoot.findViewById(logPanelHeaderId);
        View body = logPanelRoot.findViewById(logPanelBodyId);
        ImageView chevron = logPanelRoot.findViewById(logPanelChevronId);
        if (header == null || body == null) {
            return;
        }
        final boolean[] expanded = {false};
        body.setVisibility(View.GONE);
        if (chevron != null) {
            chevron.setRotation(0f);
        }
        header.setContentDescription("展开运行日志");
        header.setOnClickListener(v -> {
            expanded[0] = !expanded[0];
            body.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
            header.setContentDescription(expanded[0] ? "收起运行日志" : "展开运行日志");
            if (chevron != null) {
                chevron.animate()
                        .rotation(expanded[0] ? 90f : 0f)
                        .setDuration(160)
                        .start();
            }
        });
        logPanelHeaderBound = true;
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

    /**
     * 仅更新时间本身，供主页面的大号时钟使用。秒数通过 Span 弱化，
     * 其他页面不再把时间拼进按钮文案。
     */
    protected void startClockUpdater(TextView targetView) {
        if (timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
        final int secondsColor = targetView.getContext().getColor(R.color.mist_muted);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        timeRunnable = new Runnable() {
            @Override
            public void run() {
                String time = sdf.format(new Date());
                SpannableStringBuilder text = new SpannableStringBuilder(time);
                text.setSpan(new RelativeSizeSpan(0.62f), 5, time.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text.setSpan(new ForegroundColorSpan(secondsColor), 5, time.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                targetView.setText(text);
                timeHandler.postDelayed(this, 1000);
            }
        };
        timeHandler.post(timeRunnable);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refreshLogPanel();
        }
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
        logRunnable = null;
        timeRunnable = null;
        logPanelRoot = null;
        logPanelStreaming = false;
        logPanelHeaderBound = false;
        svLogs = null;
        tvLogs = null;
    }

    private void stopLogUpdater() {
        if (logRunnable != null) {
            logHandler.removeCallbacks(logRunnable);
            logRunnable = null;
        }
        logPanelStreaming = false;
    }

    private void startLogUpdater() {
        if (logRunnable != null) {
            logHandler.removeCallbacks(logRunnable);
        }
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
