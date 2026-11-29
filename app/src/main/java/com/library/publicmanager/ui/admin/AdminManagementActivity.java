package com.library.publicmanager.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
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
import com.library.publicmanager.data.model.UserRole;
import com.library.publicmanager.databinding.ActivityAdminManagementBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;
import com.library.publicmanager.ui.common.WindowInsetsHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Administrator-only User Management screen matching the reference role-picker flow:
 * lists registered users in {@code users}, supports searching by name/email/role,
 * and allows changing roles between Admin, Staff, Pending Approval, and Access Revoked.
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
    private String searchQuery = "";
    private UserRole roleFilter = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminManagementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyScreenInsets(
                this,
                binding.appBarLayout,
                null,
                binding.rvStaffAccounts);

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

        binding.etSearchUsers.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipPending)) {
                roleFilter = UserRole.PENDING;
            } else if (checkedIds.contains(R.id.chipStaff)) {
                roleFilter = UserRole.STAFF;
            } else if (checkedIds.contains(R.id.chipAdmin)) {
                roleFilter = UserRole.ADMIN;
            } else if (checkedIds.contains(R.id.chipRevoked)) {
                roleFilter = UserRole.REVOKED;
            } else {
                roleFilter = null;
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
                if (account == null || !account.isAuthorized()) {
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
                startObservingAllUsers();
            }

            @Override
            public void onError(String message) {
                binding.progressAdmin.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void startObservingAllUsers() {
        if (staffListReg != null) {
            return;
        }
        staffListReg = adminRepository.observeAllUsers(new AdminRepository.StaffListListener() {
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
        String normalized = InputValidators.normalizeText(searchQuery);
        List<StaffAccount> filtered = new ArrayList<>();
        for (StaffAccount account : allAccounts) {
            UserRole role = account.getUserRole();
            if (roleFilter != null && role != roleFilter) {
                continue;
            }
            if (!normalized.isEmpty()) {
                boolean matchName = account.getDisplayName() != null
                        && account.getDisplayName().toLowerCase(Locale.ROOT).contains(normalized);
                boolean matchEmail = account.getEmail() != null
                        && account.getEmail().toLowerCase(Locale.ROOT).contains(normalized);
                boolean matchRoleLabel = role.getLabel().toLowerCase(Locale.ROOT).contains(normalized);
                boolean matchRoleValue = role.getValue().toLowerCase(Locale.ROOT).contains(normalized);
                if (!matchName && !matchEmail && !matchRoleLabel && !matchRoleValue) {
                    continue;
                }
            }
            filtered.add(account);
        }

        adapter.submitList(filtered);
        binding.toolbar.setSubtitle(filtered.size() + " user(s)");
        if (filtered.isEmpty()) {
            binding.tvAdminEmpty.setText(normalized.isEmpty()
                    ? "No users found."
                    : "No users match your search.");
            binding.tvAdminEmpty.setVisibility(View.VISIBLE);
        } else {
            binding.tvAdminEmpty.setVisibility(View.GONE);
        }
    }

    @Override
    public void onChangeRoleClicked(StaffAccount targetAccount) {
        UserRole[] roles = UserRole.values();
        String[] labels = new String[roles.length];
        int initialIndex = 0;
        UserRole currentRole = targetAccount.getUserRole();
        for (int i = 0; i < roles.length; i++) {
            labels[i] = roles[i].getLabel();
            if (roles[i] == currentRole) {
                initialIndex = i;
            }
        }
        final int[] selectedIndex = {initialIndex};
        String targetName = (targetAccount.getDisplayName() != null && !targetAccount.getDisplayName().trim().isEmpty())
                ? targetAccount.getDisplayName()
                : targetAccount.getEmail();

        new AlertDialog.Builder(this)
                .setTitle("Change Role — " + targetName)
                .setSingleChoiceItems(labels, initialIndex, (dialog, which) -> selectedIndex[0] = which)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    UserRole newRole = roles[selectedIndex[0]];
                    if (newRole == currentRole) {
                        return;
                    }
                    applyRoleChange(targetAccount, newRole);
                })
                .show();
    }

    private void applyRoleChange(StaffAccount targetAccount, UserRole newRole) {
        binding.progressAdmin.setVisibility(View.VISIBLE);
        binding.tvAdminError.setVisibility(View.GONE);
        adminRepository.updateUserRole(currentAdmin, targetAccount, newRole, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                binding.progressAdmin.setVisibility(View.GONE);
                Toast.makeText(AdminManagementActivity.this,
                        "Role updated to " + newRole.getLabel() + ".",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                binding.progressAdmin.setVisibility(View.GONE);
                showError(message);
            }
        });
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
