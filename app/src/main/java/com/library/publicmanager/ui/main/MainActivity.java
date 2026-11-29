package com.library.publicmanager.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.FirebaseConfigHelper;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ActivityMainBinding;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.ui.admin.AdminManagementActivity;
import com.library.publicmanager.ui.admin.LendingConfigActivity;
import com.library.publicmanager.ui.admin.SampleDataActivity;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;
import com.library.publicmanager.ui.books.BooksFragment;
import com.library.publicmanager.ui.common.ThemeManager;
import com.library.publicmanager.ui.common.WindowInsetsHelper;
import com.library.publicmanager.ui.loans.LoansFragment;
import com.library.publicmanager.ui.reports.ReportsFragment;
import com.library.publicmanager.ui.visitors.VisitorsFragment;

/**
 * Primary authenticated workspace host. Continuously monitors the signed-in staff member's
 * approval state and role, redirecting immediately if access is revoked.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private AuthRepository authRepository;
    private LibraryViewModel viewModel;
    private ListenerRegistration staffAccountReg;
    private boolean contentInitialized = false;
    private boolean isAdminUser = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyScreenInsets(
                this,
                binding.appBarLayout,
                binding.bottomNavigation,
                null);

        if (!FirebaseConfigHelper.isFirebaseConfigured(this)) {
            redirectToSignIn();
            return;
        }

        authRepository = new AuthRepository();
        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            redirectToSignIn();
            return;
        }

        viewModel = new ViewModelProvider(this).get(LibraryViewModel.class);

        setupToolbarMenu();
        setupBottomNavigation(savedInstanceState);

        binding.btnRetrySession.setOnClickListener(v -> observeCurrentStaff(user.getUid()));
        observeCurrentStaff(user.getUid());
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        if (binding != null && authRepository != null) {
            syncThemeToggleIcon();
            updateToolbarForTab(binding.bottomNavigation.getSelectedItemId());
        }
    }

    private void setupToolbarMenu() {
        syncThemeToggleIcon();
        binding.toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_toggle_theme) {
                ThemeManager.toggleDarkMode(this);
                syncThemeToggleIcon();
                return true;
            } else if (id == R.id.action_admin_approvals) {
                startActivity(new Intent(this, AdminManagementActivity.class));
                return true;
            } else if (id == R.id.action_lending_policy) {
                startActivity(new Intent(this, LendingConfigActivity.class));
                return true;
            } else if (id == R.id.action_sample_data) {
                startActivity(new Intent(this, SampleDataActivity.class));
                return true;
            } else if (id == R.id.action_sign_out) {
                viewModel.stopAllDataListeners();
                authRepository.signOut();
                redirectToSignIn();
                return true;
            }
            return false;
        });
    }

    private void syncThemeToggleIcon() {
        MenuItem themeItem = binding.toolbar.getMenu().findItem(R.id.action_toggle_theme);
        if (themeItem != null) {
            themeItem.setIcon(ThemeManager.getToggleIconRes(this));
            themeItem.setTitle(ThemeManager.isDarkModeActive(this) ? "Switch to light mode" : "Switch to dark mode");
        }
    }

    private void setupBottomNavigation(Bundle savedInstanceState) {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment selected = createFragmentForMenuId(item.getItemId());
            if (selected != null) {
                updateToolbarForTab(item.getItemId());
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, selected)
                        .commit();
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            updateToolbarForTab(R.id.nav_dashboard);
            binding.bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        } else {
            updateToolbarForTab(binding.bottomNavigation.getSelectedItemId());
        }
    }

    public void navigateToTab(int menuItemId) {
        binding.bottomNavigation.setSelectedItemId(menuItemId);
    }

    private void updateToolbarForTab(int menuId) {
        if (menuId == R.id.nav_visitors) {
            binding.toolbar.setTitle("Visitors Directory");
            binding.toolbar.setSubtitle("Registered Patrons & Borrowing History");
        } else if (menuId == R.id.nav_books) {
            binding.toolbar.setTitle("Book Catalog");
            binding.toolbar.setSubtitle("Holdings, Availability & Pricing");
        } else if (menuId == R.id.nav_loans) {
            binding.toolbar.setTitle("Borrow & Return");
            binding.toolbar.setSubtitle("Issue Books, Due Dates & Overdue Tracking");
        } else if (menuId == R.id.nav_reports) {
            binding.toolbar.setTitle("Circulation Reports");
            binding.toolbar.setSubtitle("Operational Metrics & Overdue Dues");
        } else {
            binding.toolbar.setTitle(getString(R.string.app_name));
            binding.toolbar.setSubtitle("Authorized Staff Portal");
        }
    }

    private Fragment createFragmentForMenuId(int menuId) {
        if (menuId == R.id.nav_dashboard) {
            return new DashboardFragment();
        } else if (menuId == R.id.nav_visitors) {
            return new VisitorsFragment();
        } else if (menuId == R.id.nav_books) {
            return new BooksFragment();
        } else if (menuId == R.id.nav_loans) {
            return new LoansFragment();
        } else if (menuId == R.id.nav_reports) {
            return new ReportsFragment();
        }
        return null;
    }

    private void observeCurrentStaff(String uid) {
        if (staffAccountReg != null) {
            staffAccountReg.remove();
        }
        binding.layoutSessionLoading.setVisibility(contentInitialized ? View.GONE : View.VISIBLE);
        binding.btnRetrySession.setVisibility(View.GONE);
        binding.tvSessionStatus.setText("Verifying staff access permissions...");

        staffAccountReg = authRepository.observeStaffAccount(uid, new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                AuthorizationEvaluator.AccessState state = AuthorizationEvaluator.evaluate(true, account);
                if (!AuthorizationEvaluator.hasLibraryDataAccess(state)) {
                    viewModel.stopAllDataListeners();
                    Intent intent = new Intent(MainActivity.this, AccessStatusActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }

                contentInitialized = true;
                binding.layoutSessionLoading.setVisibility(View.GONE);
                isAdminUser = AuthorizationEvaluator.hasAdminAccess(state);
                updateAdminMenuVisibility(isAdminUser);
                viewModel.setCurrentStaff(account);
            }

            @Override
            public void onError(String message) {
                if (!contentInitialized) {
                    binding.tvSessionStatus.setText("Unable to verify access: " + message);
                    binding.btnRetrySession.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void updateAdminMenuVisibility(boolean showAdmin) {
        Menu menu = binding.toolbar.getMenu();
        setMenuItemVisible(menu, R.id.action_admin_approvals, showAdmin);
        setMenuItemVisible(menu, R.id.action_lending_policy, showAdmin);
        setMenuItemVisible(menu, R.id.action_sample_data, showAdmin);
    }

    private void setMenuItemVisible(@NonNull Menu menu, int itemId, boolean visible) {
        MenuItem item = menu.findItem(itemId);
        if (item != null) {
            item.setVisible(visible);
        }
    }

    private void redirectToSignIn() {
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (staffAccountReg != null) {
            staffAccountReg.remove();
        }
        super.onDestroy();
    }
}
