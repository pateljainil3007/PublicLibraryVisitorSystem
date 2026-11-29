package com.library.publicmanager.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.appcompat.app.AppCompatDelegate;

import com.library.publicmanager.R;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Verifies persistent light/dark theme storage, icon selection, and toggle behavior.
 */
public class ThemeManagerTest {

    @Test
    public void toggleDarkMode_persistsPreferenceAndFlipsIcon() {
        Map<String, Integer> store = new HashMap<>();
        Context context = mockPrefsContext(store, Configuration.UI_MODE_NIGHT_NO);

        assertFalse(ThemeManager.isDarkModeActive(context));
        assertEquals(R.drawable.ic_dark_mode, ThemeManager.getToggleIconRes(context));

        boolean enabledDark = ThemeManager.toggleDarkMode(context);
        assertTrue(enabledDark);
        assertEquals(Integer.valueOf(AppCompatDelegate.MODE_NIGHT_YES), store.get("night_mode"));
        assertTrue(ThemeManager.isDarkModeActive(context));
        assertEquals(R.drawable.ic_light_mode, ThemeManager.getToggleIconRes(context));

        // Simulate cold restart reading persisted preference
        ThemeManager.applySavedTheme(context);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());

        boolean stillDarkAfterSecondToggle = ThemeManager.toggleDarkMode(context);
        assertFalse(stillDarkAfterSecondToggle);
        assertEquals(Integer.valueOf(AppCompatDelegate.MODE_NIGHT_NO), store.get("night_mode"));
        assertFalse(ThemeManager.isDarkModeActive(context));
        assertEquals(R.drawable.ic_dark_mode, ThemeManager.getToggleIconRes(context));
    }

    private Context mockPrefsContext(Map<String, Integer> store, int systemUiMode) {
        Context context = mock(Context.class);
        SharedPreferences prefs = mock(SharedPreferences.class);
        SharedPreferences.Editor editor = mock(SharedPreferences.Editor.class);
        Resources resources = mock(Resources.class);
        Configuration config = new Configuration();
        config.uiMode = systemUiMode;

        when(context.getSharedPreferences(anyString(), anyInt())).thenReturn(prefs);
        when(context.getResources()).thenReturn(resources);
        when(resources.getConfiguration()).thenReturn(config);

        when(prefs.getInt(anyString(), anyInt())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            int fallback = inv.getArgument(1);
            return store.getOrDefault(key, fallback);
        });
        when(prefs.edit()).thenReturn(editor);
        when(editor.putInt(anyString(), anyInt())).thenAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(1));
            return editor;
        });
        when(editor.commit()).thenReturn(true);
        return context;
    }
}
