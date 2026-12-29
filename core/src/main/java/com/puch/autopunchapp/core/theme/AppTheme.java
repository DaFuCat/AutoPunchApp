package com.puch.autopunchapp.core.theme;

import com.puch.autopunchapp.core.R;

import androidx.annotation.StyleRes;

/**
 * 应用支持的预设主题。浅色主题共用中性色，只替换强调色；暗黑主题替换完整色板。
 */
public enum AppTheme {
    MIST(
            "mist", "雾青", "浅色", false,
            R.style.Theme_AutoPunchApp_Mist,
            R.style.Theme_AutoPunchApp_Dialog_Mist,
            R.color.palette_mist_accent,
            R.color.palette_light_on_accent),
    OCEAN(
            "ocean", "海蓝", "浅色", false,
            R.style.Theme_AutoPunchApp_Ocean,
            R.style.Theme_AutoPunchApp_Dialog_Ocean,
            R.color.palette_ocean_accent,
            R.color.palette_light_on_accent),
    INDIGO(
            "indigo", "靛紫", "浅色", false,
            R.style.Theme_AutoPunchApp_Indigo,
            R.style.Theme_AutoPunchApp_Dialog_Indigo,
            R.color.palette_indigo_accent,
            R.color.palette_light_on_accent),
    PINE(
            "pine", "松绿", "浅色", false,
            R.style.Theme_AutoPunchApp_Pine,
            R.style.Theme_AutoPunchApp_Dialog_Pine,
            R.color.palette_pine_accent,
            R.color.palette_light_on_accent),
    AMBER(
            "amber", "暖棕", "浅色", false,
            R.style.Theme_AutoPunchApp_Amber,
            R.style.Theme_AutoPunchApp_Dialog_Amber,
            R.color.palette_amber_accent,
            R.color.palette_light_on_accent),
    DARK(
            "dark", "暗黑", "深色", true,
            R.style.Theme_AutoPunchApp_Dark,
            R.style.Theme_AutoPunchApp_Dialog_Dark,
            R.color.palette_dark_page,
            R.color.palette_dark_accent);

    private final String id;
    private final String displayName;
    private final String modeLabel;
    private final boolean dark;
    private final int themeResId;
    private final int dialogThemeResId;
    private final int swatchColorResId;
    private final int swatchCheckColorResId;

    AppTheme(String id, String displayName, String modeLabel, boolean dark,
             @StyleRes int themeResId, @StyleRes int dialogThemeResId,
             int swatchColorResId, int swatchCheckColorResId) {
        this.id = id;
        this.displayName = displayName;
        this.modeLabel = modeLabel;
        this.dark = dark;
        this.themeResId = themeResId;
        this.dialogThemeResId = dialogThemeResId;
        this.swatchColorResId = swatchColorResId;
        this.swatchCheckColorResId = swatchCheckColorResId;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getModeLabel() {
        return modeLabel;
    }

    public boolean isDark() {
        return dark;
    }

    @StyleRes
    public int getThemeResId(boolean dialog) {
        return dialog ? dialogThemeResId : themeResId;
    }

    public int getSwatchColorResId() {
        return swatchColorResId;
    }

    public int getSwatchCheckColorResId() {
        return swatchCheckColorResId;
    }

    public static AppTheme fromId(String id) {
        if (id != null) {
            for (AppTheme theme : values()) {
                if (theme.id.equals(id)) {
                    return theme;
                }
            }
        }
        return MIST;
    }
}
