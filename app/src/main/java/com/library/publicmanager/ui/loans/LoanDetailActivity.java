package com.library.publicmanager.ui.loans;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.library.publicmanager.R;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.databinding.ActivityLoanDetailBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.books.BookDetailActivity;
import com.library.publicmanager.ui.common.BaseApprovedActivity;
import com.library.publicmanager.ui.common.DatePickerHelper;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.visitors.VisitorDetailActivity;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Displays complete details of a single loan including timeline, separate purchase price vs
 * estimated overdue charge, and atomic book return controls.
 */
public class LoanDetailActivity extends BaseApprovedActivity {

    public static final String EXTRA_LOAN_ID = "extra_loan_id";

    private ActivityLoanDetailBinding binding;
    private LibraryRepository repository;
    private AdminRepository adminRepository;
    private String loanId;
    private Loan currentLoan;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoanDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        loanId = getIntent().getStringExtra(EXTRA_LOAN_ID);
        if (loanId == null || loanId.trim().isEmpty()) {
            finish();
            return;
        }

        repository = new LibraryRepository();
        adminRepository = new AdminRepository();

        binding.etReturnDate.setText(LocalDate.now().toString());
        binding.etReturnDate.setOnClickListener(v ->
                DatePickerHelper.showDatePicker(
                        getSupportFragmentManager(),
                        "Select Return Date",
                        binding.etReturnDate.getText() != null ? binding.etReturnDate.getText().toString() : "",
                        iso -> {
                            binding.etReturnDate.setText(iso);
                            if (currentLoan != null) {
                                renderChargesAndTimeline(currentLoan, iso);
                            }
                        }));

        binding.btnConfirmReturn.setOnClickListener(v -> confirmReturn());
        binding.btnViewVisitor.setOnClickListener(v -> {
            if (currentLoan != null) {
                Intent intent = new Intent(this, VisitorDetailActivity.class);
                intent.putExtra(VisitorDetailActivity.EXTRA_VISITOR_ID, currentLoan.getVisitorId());
                startActivity(intent);
            }
        });
        binding.btnViewBook.setOnClickListener(v -> {
            if (currentLoan != null) {
                Intent intent = new Intent(this, BookDetailActivity.class);
                intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, currentLoan.getBookId());
                startActivity(intent);
            }
        });

        loadConfigAndLoan();
    }

    private void loadConfigAndLoan() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig result) {
                lendingConfig = result;
                loadLoan();
            }

            @Override
            public void onError(String message) {
                loadLoan();
            }
        });
    }

    private void loadLoan() {
        binding.progressLoanDetail.setVisibility(View.VISIBLE);
        repository.getLoanById(loanId, new ResultCallback<Loan>() {
            @Override
            public void onSuccess(Loan loan) {
                binding.progressLoanDetail.setVisibility(View.GONE);
                binding.tvLoanDetailError.setVisibility(View.GONE);
                currentLoan = loan;
                renderLoan(loan);
            }

            @Override
            public void onError(String message) {
                binding.progressLoanDetail.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void renderLoan(Loan loan) {
        binding.tvBookTitle.setText(loan.getBookTitleSnapshot());
        binding.tvCatalogSnapshot.setText("Catalog / ISBN: " + loan.getBookCatalogSnapshot());
        binding.tvVisitorSnapshot.setText("Borrower: " + loan.getVisitorNameSnapshot()
                + " (" + loan.getVisitorEmailSnapshot() + ")");

        if (loan.isSampleData()) {
            UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                    R.color.sample_badge_bg, R.color.sample_badge_fg);
            binding.tvSampleBadge.setVisibility(View.VISIBLE);
        } else {
            binding.tvSampleBadge.setVisibility(View.GONE);
        }

        if (loan.getNotes() != null && !loan.getNotes().trim().isEmpty()) {
            binding.tvNotes.setText("Notes: " + loan.getNotes());
            binding.tvNotes.setVisibility(View.VISIBLE);
        } else {
            binding.tvNotes.setVisibility(View.GONE);
        }

        StringBuilder dates = new StringBuilder();
        dates.append("Checkout Date: ").append(loan.getCheckoutDate())
                .append("\nDue Date: ").append(loan.getDueDate());
        if (loan.isReturned() && loan.getReturnDate() != null) {
            dates.append("\nReturn Date: ").append(loan.getReturnDate());
        }
        binding.tvDatesBreakdown.setText(dates.toString());

        binding.cardReturnSection.setVisibility(loan.isActive() ? View.VISIBLE : View.GONE);

        String previewReturn = binding.etReturnDate.getText() != null
                ? binding.etReturnDate.getText().toString()
                : LocalDate.now().toString();
        renderChargesAndTimeline(loan, previewReturn);
    }

    private void renderChargesAndTimeline(Loan loan, String selectedReturnDateIso) {
        LocalDate today = LocalDate.now();
        String symbol = UiFormatters.currencySymbol(lendingConfig);

        Loan displayLoan = loan;
        if (loan.isActive() && InputValidators.parseIsoDate(selectedReturnDateIso) != null) {
            // Live estimate when previewing return date vs today
            Loan preview = new Loan();
            preview.setCheckoutDate(loan.getCheckoutDate());
            preview.setDueDate(loan.getDueDate());
            preview.setStatus(loan.getStatus());
            preview.setDailyOverdueRateSnapshot(loan.getDailyOverdueRateSnapshot());
            preview.setPurchasePriceSnapshot(loan.getPurchasePriceSnapshot());
            displayLoan = preview;
        }

        LocalDate refDate = loan.isActive()
                ? (InputValidators.parseIsoDate(selectedReturnDateIso) != null
                    ? InputValidators.parseIsoDate(selectedReturnDateIso)
                    : today)
                : today;
        // Ensure active overdue badge reflects actual current date (today), while estimate can reflect selected return date.
        LoanCalculator.LoanMetrics todayMetrics = LoanCalculator.evaluate(displayLoan, today);
        LoanCalculator.LoanMetrics selectedMetrics = LoanCalculator.evaluate(displayLoan, refDate);

        if (todayMetrics.isReturned()) {
            UiFormatters.styleBadge(binding.tvLoanStatusBadge, "RETURNED",
                    R.color.status_success_bg, R.color.status_success_fg);
        } else if (todayMetrics.isOverdueNow()) {
            UiFormatters.styleBadge(binding.tvLoanStatusBadge, "OVERDUE",
                    R.color.status_error_bg, R.color.status_error_fg);
        } else {
            UiFormatters.styleBadge(binding.tvLoanStatusBadge, "ACTIVE",
                    R.color.status_info_bg, R.color.status_info_fg);
        }

        binding.tvTimelineSummary.setText(todayMetrics.formatTimelineSummary());

        binding.tvPurchasePriceValue.setText(
                UiFormatters.formatMoney(todayMetrics.getPurchasePrice().doubleValue(), symbol));

        binding.tvEstimatedOverdueValue.setText(
                UiFormatters.formatMoney(selectedMetrics.getEstimatedOverdueCharge().doubleValue(), symbol));
        binding.tvOverdueFormula.setText(selectedMetrics.formatExplicitOverdueFormula(symbol));
    }

    private void confirmReturn() {
        if (currentLoan == null || !currentLoan.isActive()) {
            return;
        }
        String returnDateIso = binding.etReturnDate.getText() != null
                ? binding.etReturnDate.getText().toString().trim()
                : "";
        LocalDate today = LocalDate.now();
        String dateErr = InputValidators.validateReturnDate(currentLoan.getCheckoutDate(), returnDateIso, today);
        if (dateErr != null) {
            binding.tilReturnDate.setError(dateErr);
            return;
        }
        binding.tilReturnDate.setError(null);

        Loan simulated = new Loan();
        simulated.setCheckoutDate(currentLoan.getCheckoutDate());
        simulated.setDueDate(currentLoan.getDueDate());
        simulated.setReturnDate(returnDateIso);
        simulated.setStatus(Loan.STATUS_RETURNED);
        simulated.setDailyOverdueRateSnapshot(currentLoan.getDailyOverdueRateSnapshot());
        simulated.setPurchasePriceSnapshot(currentLoan.getPurchasePriceSnapshot());
        LoanCalculator.LoanMetrics metrics = LoanCalculator.evaluate(simulated, today);
        String symbol = UiFormatters.currencySymbol(lendingConfig);

        new AlertDialog.Builder(this)
                .setTitle("Confirm Return")
                .setMessage(String.format(Locale.US,
                        "Mark \"%s\" as returned on %s?\n\n%s\n\nBook purchase price (reference only): %s",
                        currentLoan.getBookTitleSnapshot(),
                        returnDateIso,
                        metrics.formatExplicitOverdueFormula(symbol),
                        UiFormatters.formatMoney(metrics.getPurchasePrice().doubleValue(), symbol)))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm Return", (dialog, which) -> {
                    binding.progressLoanDetail.setVisibility(View.VISIBLE);
                    binding.btnConfirmReturn.setEnabled(false);
                    repository.returnBook(loanId, returnDateIso, today, getActingUid(), new ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            binding.progressLoanDetail.setVisibility(View.GONE);
                            Toast.makeText(LoanDetailActivity.this,
                                    "Book returned and inventory updated.",
                                    Toast.LENGTH_SHORT).show();
                            loadLoan();
                        }

                        @Override
                        public void onError(String message) {
                            binding.progressLoanDetail.setVisibility(View.GONE);
                            binding.btnConfirmReturn.setEnabled(true);
                            showError(message);
                        }
                    });
                })
                .show();
    }

    private void showError(String message) {
        binding.tvLoanDetailError.setText(message);
        binding.tvLoanDetailError.setVisibility(View.VISIBLE);
    }
}
