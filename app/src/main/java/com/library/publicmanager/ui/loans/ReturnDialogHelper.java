package com.library.publicmanager.ui.loans;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.Toast;

import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.common.UiFormatters;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Shared confirmation flow for returning an active book loan while clearly distinguishing
 * the book's catalog purchase price from any estimated overdue charge.
 */
public final class ReturnDialogHelper {

    private ReturnDialogHelper() {
    }

    public static void showReturnConfirmation(
            Context context,
            Loan loan,
            LendingConfig config,
            String actingStaffUid,
            Runnable onReturned) {
        if (loan == null || !loan.isActive()) {
            Toast.makeText(context, "This loan is already returned.", Toast.LENGTH_SHORT).show();
            return;
        }
        LocalDate today = LocalDate.now();
        String todayIso = today.toString();
        String symbol = UiFormatters.currencySymbol(config);

        Loan simulated = new Loan();
        simulated.setCheckoutDate(loan.getCheckoutDate());
        simulated.setDueDate(loan.getDueDate());
        simulated.setReturnDate(todayIso);
        simulated.setStatus(Loan.STATUS_RETURNED);
        simulated.setDailyOverdueRateSnapshot(loan.getDailyOverdueRateSnapshot());
        simulated.setPurchasePriceSnapshot(loan.getPurchasePriceSnapshot());

        LoanCalculator.LoanMetrics metrics = LoanCalculator.evaluate(simulated, today);

        String message = String.format(Locale.US,
                "Book: %s\nVisitor: %s\nReturn Date: %s\n%s\n\nEstimated Overdue Charge:\n%s\n\n"
                        + "Book Purchase Price (catalog reference only, not charged): %s",
                loan.getBookTitleSnapshot(),
                loan.getVisitorNameSnapshot(),
                todayIso,
                metrics.formatTimelineSummary(),
                metrics.formatExplicitOverdueFormula(symbol),
                UiFormatters.formatMoney(metrics.getPurchasePrice().doubleValue(), symbol));

        new AlertDialog.Builder(context)
                .setTitle("Confirm Book Return")
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm Return", (dialog, which) -> {
                    LibraryRepository repo = new LibraryRepository();
                    repo.returnBook(loan.getId(), todayIso, today, actingStaffUid, new ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Toast.makeText(context, "Book marked as returned and inventory updated.", Toast.LENGTH_SHORT).show();
                            if (onReturned != null) {
                                onReturned.run();
                            }
                        }

                        @Override
                        public void onError(String errorMessage) {
                            new AlertDialog.Builder(context)
                                    .setTitle("Return Failed")
                                    .setMessage(errorMessage)
                                    .setPositiveButton("OK", null)
                                    .show();
                        }
                    });
                })
                .show();
    }
}
