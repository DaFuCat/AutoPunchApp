package com.puch.autopunchapp.core.base;

import com.puch.autopunchapp.core.R;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.ui.LogViewerBottomSheet;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 功能页面公共基类：提供时间更新和运行日志入口。
 * 运行日志现在在独立底部面板中查看，不再嵌入页面的滚动容器。
 */
public abstract class BaseLogFragment extends Fragment {

    protected final Handler timeHandler = new Handler(Looper.getMainLooper());
    protected Runnable timeRunnable;

    private View logEntryRoot;
    private int logEntryCardId;
    private int logEntryHeaderId;
    private boolean logEntryClickBound;

    /**
     * 根据设置显示或隐藏页面底部的运行日志入口。
     * 点击入口会在独立的底部面板中打开日志，避免与外层页面争抢滚动手势。
     */
    protected void initLogViewsIfEnabled(View view, int logCardId, int headerId) {
        logEntryRoot = view;
        logEntryCardId = logCardId;
        logEntryHeaderId = headerId;
        refreshLogPanel();
    }

    /**
     * 在页面重新显示时重新读取日志入口开关，使设置切换无需重启应用。
     */
    protected void refreshLogPanel() {
        if (logEntryRoot == null || getContext() == null) {
            return;
        }
        View logCard = logEntryRoot.findViewById(logEntryCardId);
        boolean show = new AppSettings(requireContext()).isShowLogPanel();
        if (logCard != null) {
            logCard.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (show && !logEntryClickBound) {
            View header = logEntryRoot.findViewById(logEntryHeaderId);
            if (header == null) {
                return;
            }
            header.setContentDescription(getString(R.string.log_viewer_open));
            header.setOnClickListener(v -> showLogViewer());
            logEntryClickBound = true;
        }
    }

    private void showLogViewer() {
        if (!isAdded() || getParentFragmentManager().isStateSaved()) {
            return;
        }
        if (getParentFragmentManager().findFragmentByTag(LogViewerBottomSheet.TAG) != null) {
            return;
        }
        new LogViewerBottomSheet().show(getParentFragmentManager(), LogViewerBottomSheet.TAG);
    }

    /**
     * 启动时间更新器，将时间和指定前缀一起显示在同一个 TextView。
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
     * 仅更新时间本身，供主页面的大号时钟使用。秒数通过 Span 弱化。
     */
    protected void startClockUpdater(TextView targetView) {
        if (timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
        final int secondsColor = ThemeColors.resolve(targetView.getContext(), R.attr.themeTextSecondary);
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
        if (timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
        timeRunnable = null;
        logEntryRoot = null;
        logEntryClickBound = false;
    }
}
