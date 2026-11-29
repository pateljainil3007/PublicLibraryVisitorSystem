package com.library.publicmanager.ui.reports;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.FragmentReportsBinding;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.loans.LoanAdapter;
import com.library.publicmanager.ui.loans.LoanDetailActivity;
import com.library.publicmanager.ui.loans.ReturnDialogHelper;
import com.library.publicmanager.ui.main.LibraryViewModel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Operational lending and catalog report view with exportable plain-text summary.
 */
public class ReportsFragment extends Fragment implements LoanAdapter.LoanActionListener {

    private FragmentReportsBinding binding;
    private LibraryViewModel viewModel;
    private LoanAdapter overdueAdapter;
    private StaffAccount currentStaff;
    private String latestShareReport = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentReportsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);

        overdueAdapter = new LoanAdapter(true, this);
        binding.rvOverdueReport.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOverdueReport.setAdapter(overdueAdapter);

        binding.btnShareReport.setOnClickListener(v -> shareReport());

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getCurrentStaff().observe(getViewLifecycleOwner(), staff -> currentStaff = staff);
        viewModel.getLendingConfig().observe(getViewLifecycleOwner(), cfg -> {
            overdueAdapter.setLendingConfig(cfg);
            recomputeReport();
        });
        viewModel.getVisitors().observe(getViewLifecycleOwner(), ignored -> recomputeReport());
        viewModel.getBooks().observe(getViewLifecycleOwner(), ignored -> recomputeReport());
        viewModel.getLoans().observe(getViewLifecycleOwner(), ignored -> recomputeReport());

        viewModel.getLoansLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressReports.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getLoansError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                binding.tvReportsError.setText(err);
                binding.tvReportsError.setVisibility(View.VISIBLE);
            } else {
                binding.tvReportsError.setVisibility(View.GONE);
            }
        });
    }

    private void recomputeReport() {
        List<Visitor> visitors = viewModel.getVisitors().getValue();
        List<Book> books = viewModel.getBooks().getValue();
        List<Loan> loans = viewModel.getLoans().getValue();
        LendingConfig config = viewModel.getLendingConfig().getValue();
        String symbol = UiFormatters.currencySymbol(config);
        LocalDate today = LocalDate.now();

        int totalLoans = loans != null ? loans.size() : 0;
        int activeLoans = 0;
        int overdueLoans = 0;
        int returnedLoans = 0;
        int returnedOnTime = 0;
        BigDecimal totalEstimatedOverdueOpen = BigDecimal.ZERO;
        List<Loan> overdueList = new ArrayList<>();

        if (loans != null) {
            for (Loan l : loans) {
                try {
                    LoanCalculator.LoanMetrics m = LoanCalculator.evaluate(l, today);
                    if (m.isReturned()) {
                        returnedLoans++;
                        if (!m.isReturnedLate()) {
                            returnedOnTime++;
                        }
                    } else {
                        activeLoans++;
                        if (m.isOverdueNow()) {
                            overdueLoans++;
                            overdueList.add(l);
                            totalEstimatedOverdueOpen = totalEstimatedOverdueOpen.add(m.getEstimatedOverdueCharge());
                        }
                    }
                } catch (IllegalArgumentException ignored) {
                    // Ignore malformed dates defensively.
                }
            }
        }

        String onTimeRate = returnedLoans > 0
                ? String.format(Locale.US, "%.0f%% (%d/%d)", (returnedOnTime * 100.0) / returnedLoans, returnedOnTime, returnedLoans)
                : "N/A (no returns yet)";

        String circulationText = String.format(Locale.US,
                "Total Recorded Loans: %d\nActive Loans: %d\nOverdue Loans: %d\nReturned Loans: %d\n"
                        + "On-Time Return Rate: %s\nEstimated Overdue Total (open loans): %s",
                totalLoans,
                activeLoans,
                overdueLoans,
                returnedLoans,
                onTimeRate,
                UiFormatters.formatMoney(totalEstimatedOverdueOpen.doubleValue(), symbol));
        binding.tvCirculationMetrics.setText(circulationText);

        int activeVisitors = 0;
        int archivedVisitors = 0;
        if (visitors != null) {
            for (Visitor v : visitors) {
                if (v.isArchived()) {
                    archivedVisitors++;
                } else {
                    activeVisitors++;
                }
            }
        }

        int activeTitles = 0;
        int archivedTitles = 0;
        int totalCopies = 0;
        int availableCopies = 0;
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        if (books != null) {
            for (Book b : books) {
                if (b.isArchived()) {
                    archivedTitles++;
                } else {
                    activeTitles++;
                    totalCopies += b.getTotalCopies();
                    availableCopies += b.getAvailableCopies();
                    String cat = b.getCategory() != null ? b.getCategory() : "Uncategorized";
                    categoryCounts.put(cat, categoryCounts.getOrDefault(cat, 0) + 1);
                }
            }
        }

        StringBuilder catalogBuilder = new StringBuilder();
        catalogBuilder.append(String.format(Locale.US,
                "Active Visitors: %d (%d archived)\nActive Book Titles: %d (%d archived)\n"
                        + "Physical Copies: %d total • %d available • %d checked out",
                activeVisitors, archivedVisitors, activeTitles, archivedTitles,
                totalCopies, availableCopies, Math.max(0, totalCopies - availableCopies)));

        if (!categoryCounts.isEmpty()) {
            catalogBuilder.append("\n\nTitles by Category:");
            for (Map.Entry<String, Integer> entry : categoryCounts.entrySet()) {
                catalogBuilder.append("\n• ").append(entry.getKey()).append(": ").append(entry.getValue());
            }
        }
        String catalogText = catalogBuilder.toString();
        binding.tvCatalogMetrics.setText(catalogText);

        overdueAdapter.submitList(overdueList);
        binding.tvNoOverdueReport.setVisibility(overdueList.isEmpty() ? View.VISIBLE : View.GONE);

        latestShareReport = "Public Library Summary (" + today + ")\n\n"
                + circulationText + "\n\n" + catalogText;
    }

    private void shareReport() {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Public Library Circulation Report");
        sendIntent.putExtra(Intent.EXTRA_TEXT, latestShareReport);
        startActivity(Intent.createChooser(sendIntent, "Share Library Report"));
    }

    @Override
    public void onLoanSelected(Loan loan) {
        Intent intent = new Intent(requireContext(), LoanDetailActivity.class);
        intent.putExtra(LoanDetailActivity.EXTRA_LOAN_ID, loan.getId());
        startActivity(intent);
    }

    @Override
    public void onReturnClicked(Loan loan) {
        String uid = currentStaff != null ? currentStaff.getUid() : "";
        ReturnDialogHelper.showReturnConfirmation(
                requireContext(),
                loan,
                viewModel.getLendingConfig().getValue(),
                uid,
                null);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
