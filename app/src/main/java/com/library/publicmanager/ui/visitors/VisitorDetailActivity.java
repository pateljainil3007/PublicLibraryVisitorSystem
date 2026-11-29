package com.library.publicmanager.ui.visitors;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.ActivityVisitorDetailBinding;
import com.library.publicmanager.ui.common.BaseApprovedActivity;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.loans.CheckoutActivity;
import com.library.publicmanager.ui.loans.LoanAdapter;
import com.library.publicmanager.ui.loans.LoanDetailActivity;
import com.library.publicmanager.ui.loans.ReturnDialogHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays a visitor's profile, archive controls, and current + previous loan history.
 */
public class VisitorDetailActivity extends BaseApprovedActivity implements LoanAdapter.LoanActionListener {

    public static final String EXTRA_VISITOR_ID = "extra_visitor_id";

    private ActivityVisitorDetailBinding binding;
    private LibraryRepository repository;
    private AdminRepository adminRepository;
    private String visitorId;
    private Visitor currentVisitor;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    private LoanAdapter currentLoansAdapter;
    private LoanAdapter previousLoansAdapter;
    private ListenerRegistration loansReg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVisitorDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        visitorId = getIntent().getStringExtra(EXTRA_VISITOR_ID);
        if (visitorId == null || visitorId.trim().isEmpty()) {
            finish();
            return;
        }

        repository = new LibraryRepository();
        adminRepository = new AdminRepository();

        currentLoansAdapter = new LoanAdapter(true, this);
        previousLoansAdapter = new LoanAdapter(false, this);

        binding.rvCurrentLoans.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCurrentLoans.setAdapter(currentLoansAdapter);
        binding.rvPreviousLoans.setLayoutManager(new LinearLayoutManager(this));
        binding.rvPreviousLoans.setAdapter(previousLoansAdapter);

        binding.btnEditVisitor.setOnClickListener(v -> {
            Intent intent = new Intent(this, VisitorFormActivity.class);
            intent.putExtra(VisitorFormActivity.EXTRA_VISITOR_ID, visitorId);
            startActivity(intent);
        });

        binding.btnArchiveVisitor.setOnClickListener(v -> confirmArchiveToggle());

        binding.btnCheckoutForVisitor.setOnClickListener(v -> {
            Intent intent = new Intent(this, CheckoutActivity.class);
            intent.putExtra(CheckoutActivity.EXTRA_VISITOR_ID, visitorId);
            startActivity(intent);
        });

        loadLendingConfig();
        observeLoans();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (visitorId != null) {
            loadVisitor();
        }
    }

    private void loadLendingConfig() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig result) {
                lendingConfig = result;
                currentLoansAdapter.setLendingConfig(result);
                previousLoansAdapter.setLendingConfig(result);
            }

            @Override
            public void onError(String message) {
                // Keep defaults.
            }
        });
    }

    private void loadVisitor() {
        binding.progressVisitorDetail.setVisibility(View.VISIBLE);
        repository.getVisitorById(visitorId, new ResultCallback<Visitor>() {
            @Override
            public void onSuccess(Visitor visitor) {
                binding.progressVisitorDetail.setVisibility(View.GONE);
                binding.tvVisitorDetailError.setVisibility(View.GONE);
                currentVisitor = visitor;
                renderVisitor(visitor);
            }

            @Override
            public void onError(String message) {
                binding.progressVisitorDetail.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void renderVisitor(Visitor visitor) {
        binding.tvVisitorName.setText(visitor.getFullName());
        binding.tvVisitorEmail.setText("Email: " + visitor.getEmail());
        binding.tvVisitorPhone.setText("Phone: " + visitor.getPhone());
        binding.tvVisitorDob.setText("Date of Birth: " + visitor.getDateOfBirth());
        binding.tvVisitorAddress.setText("Address: " + visitor.getAddress());

        if (visitor.isSampleData()) {
            UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                    R.color.sample_badge_bg, R.color.sample_badge_fg);
            binding.tvSampleBadge.setVisibility(View.VISIBLE);
        } else {
            binding.tvSampleBadge.setVisibility(View.GONE);
        }

        if (visitor.isArchived()) {
            UiFormatters.styleBadge(binding.tvArchiveBadge, "ARCHIVED",
                    R.color.status_neutral_bg, R.color.status_neutral_fg);
            binding.btnArchiveVisitor.setText("Restore");
            binding.btnCheckoutForVisitor.setEnabled(false);
        } else {
            UiFormatters.styleBadge(binding.tvArchiveBadge, "ACTIVE",
                    R.color.status_success_bg, R.color.status_success_fg);
            binding.btnArchiveVisitor.setText("Archive");
            binding.btnCheckoutForVisitor.setEnabled(true);
        }
    }

    private void observeLoans() {
        loansReg = repository.observeLoansForVisitor(visitorId, new LibraryRepository.ListListener<Loan>() {
            @Override
            public void onDataChanged(List<Loan> items) {
                List<Loan> current = new ArrayList<>();
                List<Loan> previous = new ArrayList<>();
                for (Loan loan : items) {
                    if (loan.isActive()) {
                        current.add(loan);
                    } else {
                        previous.add(loan);
                    }
                }
                currentLoansAdapter.submitList(current);
                previousLoansAdapter.submitList(previous);
                binding.tvNoCurrentLoans.setVisibility(current.isEmpty() ? View.VISIBLE : View.GONE);
                binding.tvNoPreviousLoans.setVisibility(previous.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    private void confirmArchiveToggle() {
        if (currentVisitor == null) {
            return;
        }
        boolean targetArchive = !currentVisitor.isArchived();
        String title = targetArchive ? "Archive Visitor?" : "Restore Visitor?";
        String msg = targetArchive
                ? "Archived visitors are hidden from active checkout lists while preserving loan history."
                : "Restore this visitor to active library membership.";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    binding.progressVisitorDetail.setVisibility(View.VISIBLE);
                    repository.setVisitorArchived(currentVisitor, targetArchive, getActingUid(), new ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            binding.progressVisitorDetail.setVisibility(View.GONE);
                            Toast.makeText(VisitorDetailActivity.this,
                                    targetArchive ? "Visitor archived." : "Visitor restored.",
                                    Toast.LENGTH_SHORT).show();
                            loadVisitor();
                        }

                        @Override
                        public void onError(String message) {
                            binding.progressVisitorDetail.setVisibility(View.GONE);
                            showError(message);
                        }
                    });
                })
                .show();
    }

    private void showError(String message) {
        binding.tvVisitorDetailError.setText(message);
        binding.tvVisitorDetailError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onLoanSelected(Loan loan) {
        Intent intent = new Intent(this, LoanDetailActivity.class);
        intent.putExtra(LoanDetailActivity.EXTRA_LOAN_ID, loan.getId());
        startActivity(intent);
    }

    @Override
    public void onReturnClicked(Loan loan) {
        ReturnDialogHelper.showReturnConfirmation(this, loan, lendingConfig, getActingUid(), null);
    }

    @Override
    protected void onDestroy() {
        if (loansReg != null) {
            loansReg.remove();
        }
        super.onDestroy();
    }
}
