package com.library.publicmanager.ui.loans;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.FragmentLoansBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.main.LibraryViewModel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays active, overdue, returned, and historical loans with search and quick return controls.
 */
public class LoansFragment extends Fragment implements LoanAdapter.LoanActionListener {

    private FragmentLoansBinding binding;
    private LibraryViewModel viewModel;
    private LoanAdapter adapter;
    private StaffAccount currentStaff;

    private final List<Loan> allLoans = new ArrayList<>();
    private String searchQuery = "";
    private String filterMode = "active";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentLoansBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);

        adapter = new LoanAdapter(true, this);
        binding.rvLoans.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLoans.setAdapter(adapter);

        binding.fabNewLoan.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CheckoutActivity.class)));
        binding.btnRetryLoans.setOnClickListener(v -> viewModel.retryAllListeners());

        binding.etSearchLoans.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupLoanFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipLoansOverdue)) {
                filterMode = "overdue";
            } else if (checkedIds.contains(R.id.chipLoansReturned)) {
                filterMode = "returned";
            } else if (checkedIds.contains(R.id.chipLoansAll)) {
                filterMode = "all";
            } else {
                filterMode = "active";
            }
            applyFilters();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getCurrentStaff().observe(getViewLifecycleOwner(), staff -> currentStaff = staff);
        viewModel.getLendingConfig().observe(getViewLifecycleOwner(), adapter::setLendingConfig);

        viewModel.getLoansLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoans.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));

        viewModel.getLoansError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                binding.tvLoansError.setText(err);
                binding.layoutLoansError.setVisibility(View.VISIBLE);
            } else {
                binding.layoutLoansError.setVisibility(View.GONE);
            }
        });

        viewModel.getLoans().observe(getViewLifecycleOwner(), loans -> {
            allLoans.clear();
            if (loans != null) {
                allLoans.addAll(loans);
            }
            applyFilters();
        });
    }

    private void applyFilters() {
        String normalized = InputValidators.normalizeText(searchQuery);
        LocalDate today = LocalDate.now();
        List<Loan> filtered = new ArrayList<>();

        for (Loan loan : allLoans) {
            boolean matchesFilter = false;
            switch (filterMode) {
                case "active":
                    matchesFilter = loan.isActive();
                    break;
                case "overdue":
                    if (loan.isActive()) {
                        try {
                            matchesFilter = LoanCalculator.evaluate(loan, today).isOverdueNow();
                        } catch (IllegalArgumentException ignored) {
                            matchesFilter = false;
                        }
                    }
                    break;
                case "returned":
                    matchesFilter = loan.isReturned();
                    break;
                default:
                    matchesFilter = true;
                    break;
            }
            if (!matchesFilter) {
                continue;
            }

            if (!normalized.isEmpty()) {
                boolean matchBook = loan.getBookTitleSnapshot() != null
                        && loan.getBookTitleSnapshot().toLowerCase(Locale.ROOT).contains(normalized);
                boolean matchCatalog = loan.getBookCatalogSnapshot() != null
                        && loan.getBookCatalogSnapshot().toLowerCase(Locale.ROOT).contains(normalized);
                boolean matchVisitor = loan.getVisitorNameSnapshot() != null
                        && loan.getVisitorNameSnapshot().toLowerCase(Locale.ROOT).contains(normalized);
                if (!matchBook && !matchCatalog && !matchVisitor) {
                    continue;
                }
            }
            filtered.add(loan);
        }

        adapter.submitList(filtered);
        boolean isLoading = Boolean.TRUE.equals(viewModel.getLoansLoading().getValue());
        binding.tvLoansEmpty.setVisibility(!isLoading && filtered.isEmpty() ? View.VISIBLE : View.GONE);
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
