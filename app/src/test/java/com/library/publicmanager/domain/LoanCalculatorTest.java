package com.library.publicmanager.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.library.publicmanager.data.model.Loan;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LoanCalculatorTest {

    @Test
    public void evaluate_activeLoanWithinDueDate() {
        Loan loan = makeLoan("2026-11-20", "2026-12-04", null, Loan.STATUS_ACTIVE, 35.00, 0.50);
        LoanCalculator.LoanMetrics m = LoanCalculator.evaluate(loan, LocalDate.of(2026, 11, 25));

        assertEquals(5L, m.getDaysBorrowed());
        assertEquals(9L, m.getDaysRemaining());
        assertEquals(0L, m.getDaysOverdue());
        assertFalse(m.isOverdueNow());
        assertEquals(new BigDecimal("0.00"), m.getEstimatedOverdueCharge());
        assertEquals(new BigDecimal("35.00"), m.getPurchasePrice());
        assertEquals("Borrowed 5 days • 9 days remaining", m.formatTimelineSummary());
    }

    @Test
    public void evaluate_activeOverdueLoanSeparatesPurchasePriceFromEstimate() {
        // 4 days * ₹5.00/day = ₹20.00 (purchase price ₹495.00 must never be added)
        Loan loan = makeLoan("2026-11-01", "2026-11-15", null, Loan.STATUS_ACTIVE, 495.00, 5.00);
        LoanCalculator.LoanMetrics m = LoanCalculator.evaluate(loan, LocalDate.of(2026, 11, 19));

        assertEquals(18L, m.getDaysBorrowed());
        assertEquals(0L, m.getDaysRemaining());
        assertEquals(4L, m.getDaysOverdue());
        assertTrue(m.isOverdueNow());
        assertEquals(new BigDecimal("20.00"), m.getEstimatedOverdueCharge());
        assertEquals(new BigDecimal("495.00"), m.getPurchasePrice());
        assertTrue(m.formatExplicitOverdueFormula("₹").contains("4 overdue days"));
        assertTrue(m.formatExplicitOverdueFormula("₹").contains("₹20.00"));
        assertTrue(m.formatExplicitOverdueFormula("₹").contains("estimated overdue charge"));
    }

    @Test
    public void evaluate_returnedLoanStopsClockAtReturnDate() {
        Loan loan = makeLoan("2026-10-01", "2026-10-15", "2026-10-18", Loan.STATUS_RETURNED, 25.00, 0.50);
        // Even evaluated months later, daysBorrowed and daysOverdue reflect actual returnDate (17 days, 3 days late)
        LoanCalculator.LoanMetrics m = LoanCalculator.evaluate(loan, LocalDate.of(2026, 11, 29));

        assertTrue(m.isReturned());
        assertTrue(m.isReturnedLate());
        assertFalse(m.isOverdueNow());
        assertEquals(17L, m.getDaysBorrowed());
        assertEquals(3L, m.getDaysOverdue());
        assertEquals(new BigDecimal("1.50"), m.getEstimatedOverdueCharge());
    }

    private Loan makeLoan(
            String checkout,
            String due,
            String returned,
            String status,
            double purchasePrice,
            double dailyRate) {
        Loan loan = new Loan();
        loan.setCheckoutDate(checkout);
        loan.setDueDate(due);
        loan.setReturnDate(returned);
        loan.setStatus(status);
        loan.setPurchasePriceSnapshot(purchasePrice);
        loan.setDailyOverdueRateSnapshot(dailyRate);
        return loan;
    }
}
