package com.puch.autopunchapp.core.theme;

import android.content.Context;
import android.util.TypedValue;

/**
 * 读取当前主题属性，供 Java 动态生成的文字颜色和状态色使用。
 */
public final class ThemeColors {

    private ThemeColors() {
    }

    public static int resolve(Context context, int attrResId) {
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(attrResId, value, true)) {
            throw new IllegalStateException("Theme attribute not resolved: " + attrResId);
        }
        return value.data;
    }
}
