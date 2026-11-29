package com.library.publicmanager.data.model;

import com.google.firebase.Timestamp;

/**
 * Configurable library lending defaults stored in {@code librarySettings/lendingConfig}.
 */
public class LendingConfig {

    public static final int DEFAULT_LOAN_DAYS = 14;
    public static final double DEFAULT_DAILY_OVERDUE_RATE = 5.00;
    public static final String DEFAULT_CURRENCY_CODE = "INR";

    private int defaultLoanDays = DEFAULT_LOAN_DAYS;
    private double dailyOverdueRate = DEFAULT_DAILY_OVERDUE_RATE;
    private String currencyCode = DEFAULT_CURRENCY_CODE;
    private Timestamp updatedAt;
    private String updatedByUid;

    public LendingConfig() {
        // Required empty constructor for Firestore deserialization.
    }

    public LendingConfig(int defaultLoanDays, double dailyOverdueRate, String currencyCode) {
        this.defaultLoanDays = defaultLoanDays;
        this.dailyOverdueRate = dailyOverdueRate;
        this.currencyCode = currencyCode;
    }

    public static LendingConfig defaults() {
        return new LendingConfig(DEFAULT_LOAN_DAYS, DEFAULT_DAILY_OVERDUE_RATE, DEFAULT_CURRENCY_CODE);
    }

    public int getDefaultLoanDays() {
        return defaultLoanDays;
    }

    public void setDefaultLoanDays(int defaultLoanDays) {
        this.defaultLoanDays = defaultLoanDays;
    }

    public double getDailyOverdueRate() {
        return dailyOverdueRate;
    }

    public void setDailyOverdueRate(double dailyOverdueRate) {
        this.dailyOverdueRate = dailyOverdueRate;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getUpdatedByUid() {
        return updatedByUid;
    }

    public void setUpdatedByUid(String updatedByUid) {
        this.updatedByUid = updatedByUid;
    }
}
