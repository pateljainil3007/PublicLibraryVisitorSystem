package com.library.publicmanager.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ActivityAdminManagementBinding;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Administrator-only area for approving pending staff, rejecting requests,
 * revoking access, and assigning staff/admin roles.
 */
public class AdminManagementActivity extends AppCompatActivity implements AdminStaffAdapter.StaffActionListener {

    private ActivityAdminManagementBinding binding;
    private AuthRepository authRepository;
    private AdminRepository adminRepository;
    private AdminStaffAdapter adapter;

    private StaffAccount currentAdmin;
    private ListenerRegistration selfReg;
    private ListenerRegistration staffListReg;
    private final List<StaffAccount> allAccounts = new ArrayList<>();
    private String selectedFilter = "pending";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminManagementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        authRepository = new AuthRepository();
        adminRepository = new AdminRepository();
        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            redirectToSignIn();
            return;
        }

        adapter = new AdminStaffAdapter(user.getUid(), this);
        binding.rvStaffAccounts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvStaffAccounts.setAdapter(adapter);

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipPending)) {
                selectedFilter = "pending";
            } else if (checkedIds.contains(R.id.chipApproved)) {
                selectedFilter = "approved";
            } else if (checkedIds.contains(R.id.chipRevoked)) {
                selectedFilter = "revoked_or_rejected";
            } else {
                selectedFilter = "all";
            }
            applyFilter();
        });

        verifyAdminAndObserve(user);
    }

    private void verifyAdminAndObserve(FirebaseUser user) {
        binding.progressAdmin.setVisibility(View.VISIBLE);
        selfReg = authRepository.observeStaffAccount(user.getUid(), new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                if (account == null || !account.isApproved()) {
                    startActivity(new Intent(AdminManagementActivity.this, AccessStatusActivity.class));
                    finish();
                    return;
                }
                if (!account.isAdmin()) {
                    Toast.makeText(AdminManagementActivity.this,
                            "Administrator access required.", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                currentAdmin = account;
                startObservingAllStaff();
            }

            @Override
            public void onError(String message) {
                binding.progressAdmin.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void startObservingAllStaff() {
        if (staffListReg != null) {
            return;
        }
        staffListReg = adminRepository.observeAllStaffAccounts(new AdminRepository.StaffListListener() {
            @Override
            public void onStaffListChanged(List<StaffAccount> accounts) {
                binding.progressAdmin.setVisibility(View.GONE);
                binding.tvAdminError.setVisibility(View.GONE);
                allAccounts.clear();
                allAccounts.addAll(accounts);
                applyFilter();
            }

            @Override
            public void onError(String message) {
                binding.progressAdmin.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void applyFilter() {
        List<StaffAccount> filtered = new ArrayList<>();
        for (StaffAccount account : allAccounts) {
            String status = account.getStatus() != null ? account.getStatus() : StaffAccount.STATUS_PENDING;
            switch (selectedFilter) {
                case "pending":
                    if (StaffAccount.STATUS_PENDING.equals(status)) {
                        filtered.add(account);
                    }
                    break;
                case "approved":
                    if (StaffAccount.STATUS_APPROVED.equals(status)) {
                        filtered.add(account);
                    }
                    break;
                case "revoked_or_rejected":
                    if (StaffAccount.STATUS_REVOKED.equals(status) || StaffAccount.STATUS_REJECTED.equals(status)) {
                        filtered.add(account);
                    }
                    break;
                default:
                    filtered.add(account);
                    break;
            }
        }
        adapter.submitList(filtered);
        binding.tvAdminEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onApprove(StaffAccount account, String targetRole) {
        String title = StaffAccount.ROLE_ADMIN.equals(targetRole)
                ? "Approve as Administrator?"
                : "Approve as Library Staff?";
        String message = "Grant library access to " + account.getEmail() + " with role \"" + targetRole + "\".";
        confirmAction(title, message, account, StaffAccount.STATUS_APPROVED, targetRole);
    }

    @Override
    public void onReject(StaffAccount account) {
        confirmAction(
                "Reject Access Request?",
                "Decline access request for " + account.getEmail() + ". They will not be able to read or edit records.",
                account,
                StaffAccount.STATUS_REJECTED,
                StaffAccount.ROLE_STAFF);
    }

    @Override
    public void onRevoke(StaffAccount account) {
        confirmAction(
                "Revoke Staff Access?",
                "Immediately revoke access for " + account.getEmail() + ". Firestore Security Rules will block all subsequent operations.",
                account,
                StaffAccount.STATUS_REVOKED,
                account.getRole() != null ? account.getRole() : StaffAccount.ROLE_STAFF);
    }

    @Override
    public void onToggleRole(StaffAccount account, String newRole) {
        confirmAction(
                "Change Role to " + newRole + "?",
                "Update role for " + account.getEmail() + " to \"" + newRole + "\".",
                account,
                StaffAccount.STATUS_APPROVED,
                newRole);
    }

    private void confirmAction(
            String title,
            String message,
            StaffAccount targetAccount,
            String newStatus,
            String newRole) {
        EditText noteInput = new EditText(this);
        noteInput.setHint("Optional review note");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        noteInput.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setView(noteInput)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    String note = noteInput.getText() != null ? noteInput.getText().toString() : "";
                    binding.progressAdmin.setVisibility(View.VISIBLE);
                    binding.tvAdminError.setVisibility(View.GONE);
                    adminRepository.updateStaffAccess(
                            currentAdmin,
                            targetAccount,
                            newStatus,
                            newRole,
                            note,
                            new ResultCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    binding.progressAdmin.setVisibility(View.GONE);
                                    Toast.makeText(AdminManagementActivity.this,
                                            "Updated " + targetAccount.getEmail() + " (" + newStatus + ").",
                                            Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onError(String err) {
                                    binding.progressAdmin.setVisibility(View.GONE);
                                    showError(err);
                                }
                            });
                })
                .show();
    }

    private void showError(String message) {
        binding.tvAdminError.setText(message);
        binding.tvAdminError.setVisibility(View.VISIBLE);
    }

    private void redirectToSignIn() {
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (selfReg != null) {
            selfReg.remove();
        }
        if (staffListReg != null) {
            staffListReg.remove();
        }
        super.onDestroy();
    }
}
