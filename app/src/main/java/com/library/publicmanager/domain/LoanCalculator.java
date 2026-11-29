package com.library.publicmanager.domain;

import com.library.publicmanager.data.model.Loan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Computes borrowing durations, due/overdue statuses, and explicit estimated overdue charges.
 * Purchase price is always tracked independently and is never treated as an overdue fee.
 */
public final class LoanCalculator {

    private LoanCalculator() {
    }

    public static LoanMetrics evaluate(Loan loan, LocalDate referenceDate) {
        if (loan == null) {
            throw new IllegalArgumentException("Loan cannot be null.");
        }
        LocalDate checkout = InputValidators.parseIsoDate(loan.getCheckoutDate());
        LocalDate due = InputValidators.parseIsoDate(loan.getDueDate());
        if (checkout == null || due == null) {
            throw new IllegalArgumentException("Loan dates must be valid YYYY-MM-DD dates.");
        }
        LocalDate returned = InputValidators.parseIsoDate(loan.getReturnDate());
        boolean isReturned = loan.isReturned() && returned != null;

        LocalDate endDate = isReturned ? returned : referenceDate;
        long daysBorrowed = Math.max(0L, ChronoUnit.DAYS.between(checkout, endDate));

        boolean overdueNow = !isReturned && referenceDate.isAfter(due);
        boolean returnedLate = isReturned && returned.isAfter(due);

        long daysOverdue = 0L;
        long daysRemaining = 0L;
        if (isReturned) {
            if (returnedLate) {
                daysOverdue = ChronoUnit.DAYS.between(due, returned);
            }
        } else {
            if (overdueNow) {
                daysOverdue = ChronoUnit.DAYS.between(due, referenceDate);
            } else {
                daysRemaining = ChronoUnit.DAYS.between(referenceDate, due);
            }
        }

        BigDecimal dailyRate = BigDecimal.valueOf(Math.max(0.0, loan.getDailyOverdueRateSnapshot()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal estimatedOverdueCharge = dailyRate
                .multiply(BigDecimal.valueOf(daysOverdue))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal purchasePrice = BigDecimal.valueOf(Math.max(0.0, loan.getPurchasePriceSnapshot()))
                .setScale(2, RoundingMode.HALF_UP);

        return new LoanMetrics(
                daysBorrowed,
                daysRemaining,
                daysOverdue,
                overdueNow,
                returnedLate,
                isReturned,
                dailyRate,
                estimatedOverdueCharge,
                purchasePrice);
    }

    public static final class LoanMetrics {
        private final long daysBorrowed;
        private final long daysRemaining;
        private final long daysOverdue;
        private final boolean overdueNow;
        private final boolean returnedLate;
        private final boolean returned;
        private final BigDecimal dailyRate;
        private final BigDecimal estimatedOverdueCharge;
        private final BigDecimal purchasePrice;

        public LoanMetrics(
                long daysBorrowed,
                long daysRemaining,
                long daysOverdue,
                boolean overdueNow,
                boolean returnedLate,
                boolean returned,
                BigDecimal dailyRate,
                BigDecimal estimatedOverdueCharge,
                BigDecimal purchasePrice) {
            this.daysBorrowed = daysBorrowed;
            this.daysRemaining = daysRemaining;
            this.daysOverdue = daysOverdue;
            this.overdueNow = overdueNow;
            this.returnedLate = returnedLate;
            this.returned = returned;
            this.dailyRate = dailyRate;
            this.estimatedOverdueCharge = estimatedOverdueCharge;
            this.purchasePrice = purchasePrice;
        }

        public long getDaysBorrowed() {
            return daysBorrowed;
        }

        public long getDaysRemaining() {
            return daysRemaining;
        }

        public long getDaysOverdue() {
            return daysOverdue;
        }

        public boolean isOverdueNow() {
            return overdueNow;
        }

        public boolean isReturnedLate() {
            return returnedLate;
        }

        public boolean isReturned() {
            return returned;
        }

        public BigDecimal getDailyRate() {
            return dailyRate;
        }

        public BigDecimal getEstimatedOverdueCharge() {
            return estimatedOverdueCharge;
        }

        public BigDecimal getPurchasePrice() {
            return purchasePrice;
        }

        public String formatTimelineSummary() {
            if (returned) {
                if (returnedLate) {
                    return String.format(Locale.US,
                            "Borrowed %d %s • Returned %d %s late",
                            daysBorrowed, pluralDay(daysBorrowed),
                            daysOverdue, pluralDay(daysOverdue));
                }
                return String.format(Locale.US,
                        "Borrowed %d %s • Returned on time",
                        daysBorrowed, pluralDay(daysBorrowed));
            }
            if (overdueNow) {
                return String.format(Locale.US,
                        "Borrowed %d %s • %d %s overdue",
                        daysBorrowed, pluralDay(daysBorrowed),
                        daysOverdue, pluralDay(daysOverdue));
            }
            if (daysRemaining == 0) {
                return String.format(Locale.US,
                        "Borrowed %d %s • Due today",
                        daysBorrowed, pluralDay(daysBorrowed));
            }
            return String.format(Locale.US,
                    "Borrowed %d %s • %d %s remaining",
                    daysBorrowed, pluralDay(daysBorrowed),
                    daysRemaining, pluralDay(daysRemaining));
        }

        public String formatExplicitOverdueFormula(String currencySymbol) {
            return String.format(Locale.US,
                    "%d overdue %s × %s%.2f/day = %s%.2f (estimated overdue charge)",
                    daysOverdue,
                    pluralDay(daysOverdue),
                    currencySymbol,
                    dailyRate.doubleValue(),
                    currencySymbol,
                    estimatedOverdueCharge.doubleValue());
        }

        private static String pluralDay(long count) {
            return count == 1L ? "day" : "days";
        }
    }
}
