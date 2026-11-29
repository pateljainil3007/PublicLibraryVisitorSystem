package com.library.publicmanager.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ActivityLendingConfigBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.common.WindowInsetsHelper;

import java.util.Locale;

/**
 * Admin-only screen to configure the default loan period and daily overdue estimate rate.
 */
public class LendingConfigActivity extends AppCompatActivity {

    private ActivityLendingConfigBinding binding;
    private AuthRepository authRepository;
    private AdminRepository adminRepository;
    private ListenerRegistration selfReg;
    private String actingAdminUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLendingConfigBinding.inflate(getLayoutInflater());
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

        TextWatcher previewWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        binding.etDailyRate.addTextChangedListener(previewWatcher);
        binding.etCurrencyCode.addTextChangedListener(previewWatcher);

        binding.btnSaveConfig.setOnClickListener(v -> saveConfig());

        verifyAdminAndLoadConfig(user.getUid());
    }

    private void verifyAdminAndLoadConfig(String uid) {
        binding.progressConfig.setVisibility(View.VISIBLE);
        selfReg = authRepository.observeStaffAccount(uid, new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                if (account == null || !account.isApproved()) {
                    startActivity(new Intent(LendingConfigActivity.this, AccessStatusActivity.class));
                    finish();
                    return;
                }
                if (!account.isAdmin()) {
                    Toast.makeText(LendingConfigActivity.this,
                            "Administrator access required.", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                loadConfig();
            }

            @Override
            public void onError(String message) {
                binding.progressConfig.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void loadConfig() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig config) {
                binding.progressConfig.setVisibility(View.GONE);
                binding.etLoanDays.setText(String.valueOf(config.getDefaultLoanDays()));
                binding.etDailyRate.setText(String.format(Locale.US, "%.2f", config.getDailyOverdueRate()));
                binding.etCurrencyCode.setText(config.getCurrencyCode());
                updatePreview();
            }

            @Override
            public void onError(String message) {
                binding.progressConfig.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void saveConfig() {
        binding.tilLoanDays.setError(null);
        binding.tilDailyRate.setError(null);
        binding.tilCurrencyCode.setError(null);
        binding.tvConfigError.setVisibility(View.GONE);

        String daysStr = textOf(binding.etLoanDays);
        String rateStr = textOf(binding.etDailyRate);
        String currencyStr = textOf(binding.etCurrencyCode).toUpperCase(Locale.US);

        boolean valid = true;
        String daysErr = InputValidators.validateDefaultLoanDays(daysStr);
        if (daysErr != null) {
            binding.tilLoanDays.setError(daysErr);
            valid = false;
        }
        String rateErr = InputValidators.validateNonNegativeAmount(rateStr, "Daily overdue rate");
        if (rateErr != null) {
            binding.tilDailyRate.setError(rateErr);
            valid = false;
        }
        if (currencyStr.isEmpty() || currencyStr.length() > 10) {
            binding.tilCurrencyCode.setError("Enter a valid currency code (e.g. INR).");
            valid = false;
        }
        if (!valid) {
            return;
        }

        double rate = Double.parseDouble(rateStr);
        if (rate > 100.0) {
            binding.tilDailyRate.setError("Daily overdue rate cannot exceed 100.00.");
            return;
        }

        LendingConfig updated = new LendingConfig(
                Integer.parseInt(daysStr),
                rate,
                currencyStr);

        setLoading(true);
        adminRepository.saveLendingConfig(updated, actingAdminUid, new ResultCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                setLoading(false);
                Toast.makeText(LendingConfigActivity.this,
                        "Lending policy saved.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void updatePreview() {
        String rateStr = textOf(binding.etDailyRate);
        String currencyCode = textOf(binding.etCurrencyCode);
        String symbol = UiFormatters.currencySymbolFromCode(currencyCode);
        try {
            double rate = rateStr.isEmpty() ? 0.0 : Double.parseDouble(rateStr);
            double example = Math.max(0.0, rate) * 4.0;
            binding.tvRatePreview.setText(String.format(Locale.US,
                    "Preview formula: 4 overdue days × %s%.2f/day = %s%.2f (estimated overdue charge). "
                            + "Book purchase price is always displayed separately.",
                    symbol, Math.max(0.0, rate), symbol, example));
        } catch (NumberFormatException ex) {
            binding.tvRatePreview.setText("Enter a valid daily rate to preview the overdue estimate formula.");
        }
    }

    private void setLoading(boolean loading) {
        binding.progressConfig.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSaveConfig.setEnabled(!loading);
    }

    private void showError(String message) {
        binding.tvConfigError.setText(message);
        binding.tvConfigError.setVisibility(View.VISIBLE);
    }

    private String textOf(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    @Override
    protected void onDestroy() {
        if (selfReg != null) {
            selfReg.remove();
        }
        super.onDestroy();
    }
}
