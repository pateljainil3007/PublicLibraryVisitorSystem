package com.library.publicmanager.ui.common;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Configures clean edge-to-edge display and applies safe-area padding for the status bar,
 * display cutout, navigation bar, and software keyboard so top toolbars and action buttons
 * sit comfortably below system UI on Android 8 through Android 16+.
 */
public final class WindowInsetsHelper {

    private static final int EXTRA_TOP_BREATHING_DP = 10;

    private WindowInsetsHelper() {
    }

    public static void configureSystemBars(@NonNull Activity activity) {
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        WindowCompat.setDecorFitsSystemWindows(window, false);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            applyLegacyBarColors(window);
        }
        boolean isDark = ThemeManager.isDarkModeActive(activity);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(!isDark);
            controller.setAppearanceLightNavigationBars(!isDark);
        }
    }

    @SuppressWarnings("deprecation")
    private static void applyLegacyBarColors(@NonNull Window window) {
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
    }

    public static void applyScreenInsets(
            @NonNull Activity activity,
            @Nullable View topContainer,
            @Nullable View bottomContainer,
            @Nullable View scrollOrListContainer) {
        configureSystemBars(activity);
        int extraTopPx = dpToPx(activity, EXTRA_TOP_BREATHING_DP);

        if (topContainer != null) {
            applyTopInsetPadding(topContainer, extraTopPx);
        }
        if (bottomContainer != null) {
            applyBottomInsetPadding(bottomContainer, false);
        } else if (scrollOrListContainer != null) {
            applyBottomInsetPadding(scrollOrListContainer, true);
        }

        if (activity.getWindow() != null) {
            ViewCompat.requestApplyInsets(activity.getWindow().getDecorView());
        }
    }

    public static void applyStandaloneScrollInsets(
            @NonNull Activity activity,
            @Nullable View topHeaderView,
            @Nullable View bottomFooterView) {
        configureSystemBars(activity);
        int extraTopPx = dpToPx(activity, EXTRA_TOP_BREATHING_DP);
        if (topHeaderView != null) {
            applyTopInsetPadding(topHeaderView, extraTopPx);
        }
        if (bottomFooterView != null) {
            applyBottomInsetPadding(bottomFooterView, true);
        }
        if (activity.getWindow() != null) {
            ViewCompat.requestApplyInsets(activity.getWindow().getDecorView());
        }
    }

    private static void applyTopInsetPadding(@NonNull View view, int extraTopPx) {
        final int origLeft = view.getPaddingLeft();
        final int origTop = view.getPaddingTop();
        final int origRight = view.getPaddingRight();
        final int origBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(
                    origLeft + sys.left,
                    origTop + sys.top + extraTopPx,
                    origRight + sys.right,
                    origBottom);
            return insets;
        });
    }

    private static void applyBottomInsetPadding(@NonNull View view, boolean includeIme) {
        final int origLeft = view.getPaddingLeft();
        final int origTop = view.getPaddingTop();
        final int origRight = view.getPaddingRight();
        final int origBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = includeIme ? insets.getInsets(WindowInsetsCompat.Type.ime()) : Insets.NONE;
            int effectiveBottom = Math.max(sys.bottom, ime.bottom);
            v.setPadding(
                    origLeft + sys.left,
                    origTop,
                    origRight + sys.right,
                    origBottom + effectiveBottom);
            return insets;
        });
    }

    public static int dpToPx(@NonNull Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
