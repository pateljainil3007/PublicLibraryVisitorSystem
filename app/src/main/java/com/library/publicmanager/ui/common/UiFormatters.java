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
            return "₹";
        }
        String normalized = currencyCode.trim().toUpperCase(Locale.US);
        if ("INR".equals(normalized)) {
            return "₹";
        }
        if ("USD".equals(normalized)) {
            return "$";
        }
        if ("EUR".equals(normalized)) {
            return "€";
        }
        if ("GBP".equals(normalized)) {
            return "£";
        }
        try {
            return Currency.getInstance(normalized).getSymbol(new Locale("en", "IN"));
        } catch (IllegalArgumentException ex) {
            return "₹";
        }
    }

    public static String formatMoney(double amount, String symbol) {
        return String.format(Locale.US, "%s%.2f", symbol != null ? symbol : "₹", amount);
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

    public static String extractInitials(String fullName) {
        if (fullName == null) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "?";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.US);
        }
        String first = parts[0].substring(0, 1);
        String last = parts[parts.length - 1].substring(0, 1);
        return (first + last).toUpperCase(Locale.US);
    }
}
