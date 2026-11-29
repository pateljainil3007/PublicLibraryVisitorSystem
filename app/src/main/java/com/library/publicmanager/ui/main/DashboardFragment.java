package com.library.publicmanager.ui.main;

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

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.DashboardStats;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.FragmentDashboardBinding;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.admin.AdminManagementActivity;
import com.library.publicmanager.ui.admin.LendingConfigActivity;
import com.library.publicmanager.ui.admin.SampleDataActivity;
import com.library.publicmanager.ui.books.BookFormActivity;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.loans.CheckoutActivity;
import com.library.publicmanager.ui.loans.LoanAdapter;
import com.library.publicmanager.ui.loans.LoanDetailActivity;
import com.library.publicmanager.ui.loans.ReturnDialogHelper;
import com.library.publicmanager.ui.visitors.VisitorFormActivity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Library summary dashboard showing active counts, overdue attention items,
 * quick navigation, and admin-only management shortcuts.
 */
public class DashboardFragment extends Fragment implements LoanAdapter.LoanActionListener {

    private FragmentDashboardBinding binding;
    private LibraryViewModel viewModel;
    private LoanAdapter overdueAdapter;
    private StaffAccount currentStaff;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);

        overdueAdapter = new LoanAdapter(true, this);
        binding.rvOverduePreview.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOverduePreview.setAdapter(overdueAdapter);

        setupActions();
        observeViewModel();
    }

    private void setupActions() {
        binding.cardKpiVisitors.setOnClickListener(v -> navigateToTab(R.id.nav_visitors));
        binding.cardKpiBooks.setOnClickListener(v -> navigateToTab(R.id.nav_books));
        binding.cardKpiLoans.setOnClickListener(v -> navigateToTab(R.id.nav_loans));
        binding.cardKpiOverdue.setOnClickListener(v -> navigateToTab(R.id.nav_loans));

        binding.btnQuickCheckout.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CheckoutActivity.class)));
        binding.btnQuickNewVisitor.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), VisitorFormActivity.class)));
        binding.btnQuickAddBook.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), BookFormActivity.class)));
        binding.btnQuickReports.setOnClickListener(v -> navigateToTab(R.id.nav_reports));

        binding.btnAdminApprovals.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminManagementActivity.class)));
        binding.btnAdminPolicy.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LendingConfigActivity.class)));
        binding.btnAdminSampleData.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SampleDataActivity.class)));

        binding.btnDashboardRetry.setOnClickListener(v -> viewModel.retryAllListeners());
    }

    private void observeViewModel() {
        viewModel.getCurrentStaff().observe(getViewLifecycleOwner(), staff -> {
            currentStaff = staff;
            if (staff == null) {
                return;
            }
            String name = staff.getDisplayName() != null && !staff.getDisplayName().isEmpty()
                    ? staff.getDisplayName()
                    : "Library Staff";
            binding.tvGreeting.setText("Hello, " + name);
            binding.tvStaffEmailSubtitle.setText(staff.getEmail());

            boolean isAdmin = staff.isAdmin();
            UiFormatters.styleBadge(
                    binding.tvStaffRoleBadge,
                    isAdmin ? "ADMIN" : "STAFF",
                    isAdmin ? R.color.status_info_bg : R.color.status_neutral_bg,
                    isAdmin ? R.color.status_info_fg : R.color.status_neutral_fg);
            binding.cardAdminSection.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        });

        viewModel.getPendingStaffCount().observe(getViewLifecycleOwner(), count -> {
            int pending = count != null ? count : 0;
            if (pending > 0) {
                binding.btnAdminApprovals.setText(
                        String.format(Locale.US, "Staff Approvals & Roles (%d pending)", pending));
            } else {
                binding.btnAdminApprovals.setText("Staff Approvals & Roles");
            }
        });

        viewModel.getLendingConfig().observe(getViewLifecycleOwner(), overdueAdapter::setLendingConfig);

        viewModel.getDashboardStats().observe(getViewLifecycleOwner(), this::renderStats);

        viewModel.getLoans().observe(getViewLifecycleOwner(), this::renderOverduePreview);

        viewModel.getVisitorsLoading().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
        viewModel.getBooksLoading().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
        viewModel.getLoansLoading().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
        viewModel.getVisitorsError().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
        viewModel.getBooksError().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
        viewModel.getLoansError().observe(getViewLifecycleOwner(), ignored -> updateLoadingAndError());
    }

    private void renderStats(DashboardStats stats) {
        if (stats == null) {
            return;
        }
        binding.tvCountVisitors.setText(String.valueOf(stats.getActiveVisitorsCount()));
        binding.tvSubVisitors.setText(stats.getArchivedVisitorsCount() > 0
                ? stats.getArchivedVisitorsCount() + " archived"
                : "Active patrons");

        binding.tvCountBooks.setText(String.valueOf(stats.getActiveBookTitlesCount()));
        binding.tvSubBooks.setText(String.format(Locale.US, "%d / %d copies available",
                stats.getAvailableBookCopiesCount(),
                stats.getTotalBookCopiesCount()));

        binding.tvCountActiveLoans.setText(String.valueOf(stats.getActiveLoansCount()));
        binding.tvCountOverdue.setText(String.valueOf(stats.getOverdueLoansCount()));
        binding.tvSampleNoticeBanner.setVisibility(stats.isSampleDataPresent() ? View.VISIBLE : View.GONE);
    }

    private void renderOverduePreview(List<Loan> allLoans) {
        List<Loan> overdue = new ArrayList<>();
        if (allLoans != null) {
            LocalDate today = LocalDate.now();
            for (Loan loan : allLoans) {
                if (loan.isActive()) {
                    try {
                        if (LoanCalculator.evaluate(loan, today).isOverdueNow()) {
                            overdue.add(loan);
                            if (overdue.size() == 5) {
                                break;
                            }
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Skip malformed dates defensively.
                    }
                }
            }
        }
        overdueAdapter.submitList(overdue);
        binding.tvNoOverdue.setVisibility(overdue.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateLoadingAndError() {
        boolean loading = Boolean.TRUE.equals(viewModel.getVisitorsLoading().getValue())
                || Boolean.TRUE.equals(viewModel.getBooksLoading().getValue())
                || Boolean.TRUE.equals(viewModel.getLoansLoading().getValue());
        binding.progressDashboard.setVisibility(loading ? View.VISIBLE : View.GONE);

        String err = firstNonNull(
                viewModel.getVisitorsError().getValue(),
                viewModel.getBooksError().getValue(),
                viewModel.getLoansError().getValue());
        if (err != null) {
            binding.tvDashboardError.setText(err);
            binding.layoutDashboardError.setVisibility(View.VISIBLE);
        } else {
            binding.layoutDashboardError.setVisibility(View.GONE);
        }
    }

    private void navigateToTab(int menuId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToTab(menuId);
        }
    }

    private String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null && !v.isEmpty()) {
                return v;
            }
        }
        return null;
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
