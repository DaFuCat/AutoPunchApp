package com.puch.autopunchapp.core.ui;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.puch.autopunchapp.core.R;
import com.puch.autopunchapp.core.util.AppLogger;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

import java.util.List;

/**
 * 独立的运行日志查看面板。
 *
 * <p>日志放在单独的 BottomSheet 窗口中滚动，与宿主页面不在同一套触摸分发链里，
 * 因此不会再出现“滑动日志却把页面一起拖动”的嵌套滚动冲突。</p>
 *
 * <p>日志实时刷新：位于底部时自动跟随最新日志；用户向上翻阅历史时暂停自动跟随，
 * 并提供“回到底部”按钮，避免新日志把阅读位置不断拉走。</p>
 */
public class LogViewerBottomSheet extends BottomSheetDialogFragment {
    public static final String TAG = "log_viewer";
    private static final long REFRESH_INTERVAL_MS = 1000L;

    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshLogs();
            refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    private NestedScrollView logScroll;
    private TextView logText;
    private TextView summary;
    private View jumpToBottom;
    private boolean updatingContent;
    private boolean pendingScrollToBottom;
    private boolean followLatest = true;
    private String lastContent = "";
    private final Runnable finishContentUpdate = this::finishContentUpdate;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_log_viewer, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        logScroll = view.findViewById(R.id.sv_log_viewer);
        logText = view.findViewById(R.id.tv_log_viewer_text);
        summary = view.findViewById(R.id.tv_log_summary);
        jumpToBottom = view.findViewById(R.id.btn_log_bottom);

        view.findViewById(R.id.btn_log_close).setOnClickListener(v -> dismiss());
        jumpToBottom.setOnClickListener(v -> scrollToLatest());
        logScroll.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener) (scrollView, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                    if (!updatingContent) {
                        followLatest = !scrollView.canScrollVertically(1);
                        updateJumpButton();
                    }
                });
        logText.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (updatingContent && pendingScrollToBottom) {
                logScroll.post(finishContentUpdate);
            }
        });

        refreshLogs();
        refreshHandler.postDelayed(refreshRunnable, REFRESH_INTERVAL_MS);
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (!(dialog instanceof BottomSheetDialog)) {
            return;
        }
        dialog.setCanceledOnTouchOutside(true);
        View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottomSheet == null) {
            return;
        }
        bottomSheet.setBackgroundColor(Color.TRANSPARENT);
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int sheetHeight = Math.round(screenHeight * 0.86f);
        ViewGroup.LayoutParams params = bottomSheet.getLayoutParams();
        params.height = sheetHeight;
        bottomSheet.setLayoutParams(params);

        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
        behavior.setPeekHeight(sheetHeight);
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void refreshLogs() {
        if (logText == null || logScroll == null || !isAdded()) {
            return;
        }
        List<String> logs = AppLogger.getLogs();
        StringBuilder builder = new StringBuilder();
        for (String log : logs) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(log);
        }
        String content = builder.length() == 0 ? getString(R.string.log_viewer_empty) : builder.toString();
        if (content.equals(lastContent)) {
            return;
        }

        updatingContent = true;
        pendingScrollToBottom = followLatest;
        lastContent = content;
        logText.setText(content);
        summary.setText(getString(R.string.log_viewer_count, logs.size()));
        // 首屏和后续刷新都等文本完成布局后再定位；延时回调兜底高度未变化的情况。
        logScroll.postDelayed(finishContentUpdate, 120L);
    }

    private void finishContentUpdate() {
        if (!updatingContent || !isAdded() || logScroll == null) {
            return;
        }
        if (pendingScrollToBottom) {
            logScroll.fullScroll(View.FOCUS_DOWN);
            pendingScrollToBottom = false;
        }
        updatingContent = false;
        followLatest = !logScroll.canScrollVertically(1);
        updateJumpButton();
    }

    private void updateJumpButton() {
        if (jumpToBottom == null || logScroll == null) {
            return;
        }
        boolean atBottom = !logScroll.canScrollVertically(1);
        jumpToBottom.setVisibility(atBottom ? View.GONE : View.VISIBLE);
    }

    private void scrollToLatest() {
        if (logScroll == null || jumpToBottom == null) {
            return;
        }
        followLatest = true;
        pendingScrollToBottom = true;
        updatingContent = true;
        // 先隐藏“回到底部”按钮，让日志视口恢复到完整高度，再滚动到真正的底部。
        jumpToBottom.setVisibility(View.GONE);
        logScroll.postDelayed(finishContentUpdate, 60L);
    }

    @Override
    public void onDestroyView() {
        refreshHandler.removeCallbacks(refreshRunnable);
        if (logScroll != null) {
            logScroll.removeCallbacks(finishContentUpdate);
        }
        logScroll = null;
        logText = null;
        summary = null;
        jumpToBottom = null;
        super.onDestroyView();
    }
}
