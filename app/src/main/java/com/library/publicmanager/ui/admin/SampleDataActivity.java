package com.library.publicmanager.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ActivitySampleDataBinding;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;
import com.library.publicmanager.ui.common.WindowInsetsHelper;

import java.util.Locale;

/**
 * Admin-only screen for idempotently loading and safely removing fictional sample records.
 */
public class SampleDataActivity extends AppCompatActivity {

    private ActivitySampleDataBinding binding;
    private AuthRepository authRepository;
    private AdminRepository adminRepository;
    private ListenerRegistration selfReg;
    private String actingAdminUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySampleDataBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyScreenInsets(
                this,
                binding.appBarLayout,
                binding.bottomActionBar,
                binding.scrollContent);

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        authRepository = new AuthRepository();
        adminRepository = new AdminRepository();

        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, SignInActivity.class));
            finish();
            return;
        }
        actingAdminUid = user.getUid();

        binding.btnSeedSampleData.setOnClickListener(v -> confirmSeed());
        binding.btnRemoveSampleData.setOnClickListener(v -> confirmRemove());

        verifyAdmin(user.getUid());
    }

    private void verifyAdmin(String uid) {
        setLoading(true);
        selfReg = authRepository.observeStaffAccount(uid, new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                setLoading(false);
                if (account == null || !account.isApproved()) {
                    startActivity(new Intent(SampleDataActivity.this, AccessStatusActivity.class));
                    finish();
                    return;
                }
                if (!account.isAdmin()) {
                    Toast.makeText(SampleDataActivity.this,
                            "Administrator access required.", Toast.LENGTH_LONG).show();
                    finish();
                }
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void confirmSeed() {
        new AlertDialog.Builder(this)
                .setTitle("Add Sample Data?")
                .setMessage("This adds missing fictional sample visitors, books, and loans tagged [SAMPLE]. Existing records will not be overwritten or duplicated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add Sample Data", (dialog, which) -> runSeed())
                .show();
    }

    private void runSeed() {
        clearMessages();
        setLoading(true);
        adminRepository.seedSampleData(actingAdminUid, new ResultCallback<AdminRepository.SampleDataSummary>() {
            @Override
            public void onSuccess(AdminRepository.SampleDataSummary summary) {
                setLoading(false);
                String text = String.format(Locale.US,
                        "Sample data seed complete:\n• Added %d sample visitors\n• Added %d sample books\n• Added %d sample loans\n• Skipped %d already-present sample records",
                        summary.getAddedVisitors(),
                        summary.getAddedBooks(),
                        summary.getAddedLoans(),
                        summary.getSkippedExisting());
                binding.tvSampleResult.setText(text);
                binding.tvSampleResult.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void confirmRemove() {
        new AlertDialog.Builder(this)
                .setTitle("Remove Sample Data?")
                .setMessage("Deletes records tagged sampleData = true. Any sample visitor or book referenced by a non-sample loan will be preserved automatically.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove Sample Data", (dialog, which) -> runRemove())
                .show();
    }

    private void runRemove() {
        clearMessages();
        setLoading(true);
        adminRepository.removeSampleData(new ResultCallback<AdminRepository.SampleDataSummary>() {
            @Override
            public void onSuccess(AdminRepository.SampleDataSummary summary) {
                setLoading(false);
                String text = String.format(Locale.US,
                        "Sample data cleanup complete:\n• Removed %d sample loans\n• Removed %d sample books\n• Removed %d sample visitors\n• Preserved %d sample records referenced by non-sample loans",
                        summary.getRemovedLoans(),
                        summary.getRemovedBooks(),
                        summary.getRemovedVisitors(),
                        summary.getPreservedReferencedRecords());
                binding.tvSampleResult.setText(text);
                binding.tvSampleResult.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void clearMessages() {
        binding.tvSampleResult.setVisibility(View.GONE);
        binding.tvSampleError.setVisibility(View.GONE);
    }

    private void showError(String message) {
        binding.tvSampleError.setText(message);
        binding.tvSampleError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressSample.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSeedSampleData.setEnabled(!loading);
        binding.btnRemoveSampleData.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        if (selfReg != null) {
            selfReg.remove();
        }
        super.onDestroy();
    }
}
