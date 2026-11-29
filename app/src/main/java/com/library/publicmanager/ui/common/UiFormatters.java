package com.library.publicmanager.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.core.content.ContextCompat;

import com.google.firebase.Timestamp;
import com.library.publicmanager.R;
import com.library.publicmanager.data.model.LendingConfig;

import java.text.SimpleDateFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * Shared formatting and badge styling helpers for the Android UI.
 */
public final class UiFormatters {

    private UiFormatters() {
    }

    public static String currencySymbol(LendingConfig config) {
        String code = (config != null && config.getCurrencyCode() != null)
                ? config.getCurrencyCode()
                : LendingConfig.DEFAULT_CURRENCY_CODE;
        return currencySymbolFromCode(code);
    }

    public static String currencySymbolFromCode(String currencyCode) {
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            return "$";
        }
        try {
            String symbol = Currency.getInstance(currencyCode.trim().toUpperCase(Locale.US))
                    .getSymbol(Locale.US);
            if ("USD".equalsIgnoreCase(currencyCode.trim())) {
                return "$";
            }
            return symbol;
        } catch (IllegalArgumentException ex) {
            return "$";
        }
    }

    public static String formatMoney(double amount, String symbol) {
        return String.format(Locale.US, "%s%.2f", symbol != null ? symbol : "$", amount);
    }

    public static String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) {
            return "—";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        return sdf.format(timestamp.toDate());
    }

    public static void styleBadge(
            TextView badge,
            String text,
            @ColorRes int bgColorRes,
            @ColorRes int fgColorRes) {
        Context context = badge.getContext();
        badge.setText(text);
        badge.setBackgroundResource(R.drawable.bg_badge);
        badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes)));
        badge.setTextColor(ContextCompat.getColor(context, fgColorRes));
    }
}
