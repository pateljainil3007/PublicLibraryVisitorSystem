package com.library.publicmanager.ui.common;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

import com.library.publicmanager.R;

/**
 * Persists and applies the user's light/dark theme preference across the app.
 */
public final class ThemeManager {

    private static final String PREFS_NAME = "library_ui_prefs";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private ThemeManager() {
    }

    public static void applySavedTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedMode = prefs.getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        if (AppCompatDelegate.getDefaultNightMode() != savedMode) {
            AppCompatDelegate.setDefaultNightMode(savedMode);
        }
    }

    public static boolean isDarkModeActive(Context context) {
        int savedMode = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        if (savedMode == AppCompatDelegate.MODE_NIGHT_YES) {
            return true;
        }
        if (savedMode == AppCompatDelegate.MODE_NIGHT_NO) {
            return false;
        }
        int uiMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean toggleDarkMode(Context context) {
        boolean nextDark = !isDarkModeActive(context);
        int nextMode = nextDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_NIGHT_MODE, nextMode)
                .commit();
        AppCompatDelegate.setDefaultNightMode(nextMode);
        return nextDark;
    }

    public static int getToggleIconRes(Context context) {
        return isDarkModeActive(context) ? R.drawable.ic_light_mode : R.drawable.ic_dark_mode;
    }
}
