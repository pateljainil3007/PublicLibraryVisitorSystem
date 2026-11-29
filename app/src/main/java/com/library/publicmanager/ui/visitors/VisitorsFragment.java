package com.library.publicmanager.ui.visitors;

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
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.FragmentVisitorsBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.main.LibraryViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays searchable registered library visitors with active/archived filters.
 */
public class VisitorsFragment extends Fragment {

    private FragmentVisitorsBinding binding;
    private LibraryViewModel viewModel;
    private VisitorAdapter adapter;

    private final List<Visitor> allVisitors = new ArrayList<>();
    private final Map<String, Integer> activeLoanCounts = new HashMap<>();
    private String searchQuery = "";
    private String filterMode = "active";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentVisitorsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);

        adapter = new VisitorAdapter(visitor -> {
            Intent intent = new Intent(requireContext(), VisitorDetailActivity.class);
            intent.putExtra(VisitorDetailActivity.EXTRA_VISITOR_ID, visitor.getId());
            startActivity(intent);
        });

        binding.rvVisitors.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvVisitors.setAdapter(adapter);

        binding.fabAddVisitor.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), VisitorFormActivity.class)));

        binding.btnRetryVisitors.setOnClickListener(v -> viewModel.retryAllListeners());

        binding.etSearchVisitors.addTextChangedListener(new TextWatcher() {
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

        binding.chipGroupVisitorFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipVisitorsArchived)) {
                filterMode = "archived";
            } else if (checkedIds.contains(R.id.chipVisitorsAll)) {
                filterMode = "all";
            } else {
                filterMode = "active";
            }
            applyFilters();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getVisitorsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressVisitors.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));

        viewModel.getVisitorsError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                binding.tvVisitorsError.setText(err);
                binding.layoutVisitorsError.setVisibility(View.VISIBLE);
            } else {
                binding.layoutVisitorsError.setVisibility(View.GONE);
            }
        });

        viewModel.getVisitors().observe(getViewLifecycleOwner(), visitors -> {
            allVisitors.clear();
            if (visitors != null) {
                allVisitors.addAll(visitors);
            }
            applyFilters();
        });

        viewModel.getLoans().observe(getViewLifecycleOwner(), loans -> {
            activeLoanCounts.clear();
            if (loans != null) {
                for (Loan loan : loans) {
                    if (loan.isActive() && loan.getVisitorId() != null) {
                        int count = activeLoanCounts.getOrDefault(loan.getVisitorId(), 0);
                        activeLoanCounts.put(loan.getVisitorId(), count + 1);
                    }
                }
            }
            applyFilters();
        });
    }

    private void applyFilters() {
        String normalizedQuery = InputValidators.normalizeText(searchQuery);
        String digitsQuery = InputValidators.normalizePhoneDigits(searchQuery);
        List<Visitor> filtered = new ArrayList<>();

        for (Visitor v : allVisitors) {
            if ("active".equals(filterMode) && v.isArchived()) {
                continue;
            }
            if ("archived".equals(filterMode) && !v.isArchived()) {
                continue;
            }
            if (!normalizedQuery.isEmpty()) {
                boolean matchesName = v.getFullNameNormalized() != null && v.getFullNameNormalized().contains(normalizedQuery);
                boolean matchesEmail = v.getEmailNormalized() != null && v.getEmailNormalized().contains(normalizedQuery);
                boolean matchesPhone = !digitsQuery.isEmpty()
                        && v.getPhoneNormalized() != null
                        && v.getPhoneNormalized().contains(digitsQuery);
                boolean matchesRawPhone = v.getPhone() != null
                        && v.getPhone().toLowerCase().contains(normalizedQuery);
                if (!matchesName && !matchesEmail && !matchesPhone && !matchesRawPhone) {
                    continue;
                }
            }
            filtered.add(v);
        }

        adapter.submitList(filtered, activeLoanCounts);
        boolean isLoading = Boolean.TRUE.equals(viewModel.getVisitorsLoading().getValue());
        binding.tvVisitorsEmpty.setVisibility(!isLoading && filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
