package com.puch.autopunchapp.core.ui;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.puch.autopunchapp.core.theme.AppTheme;
import com.puch.autopunchapp.core.util.AppSettings;

/**
 * 所有界面的公共基类：在视图创建前应用用户选择的预设主题。
 */
public abstract class ThemedActivity extends AppCompatActivity {

    /**
     * 少数使用浮动窗口的 Activity 可返回 true 使用对应的 Dialog 主题变体。
     */
    protected boolean useDialogTheme() {
        return false;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        AppTheme theme = AppTheme.fromId(new AppSettings(this).getThemeId());
        setTheme(theme.getThemeResId(useDialogTheme()));
        super.onCreate(savedInstanceState);
    }
}
