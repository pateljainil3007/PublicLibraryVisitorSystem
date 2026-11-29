package com.library.publicmanager.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.FirebaseConfigHelper;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ActivitySignInBinding;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.main.MainActivity;

/**
 * First screen of the application: supports library staff email/password sign-in
 * and new staff registration (which always starts in {@code pending} approval status).
 */
public class SignInActivity extends AppCompatActivity {

    private ActivitySignInBinding binding;
    private AuthRepository authRepository;
    private boolean registerMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignInBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupModeToggle();
        setupActions();

        if (!FirebaseConfigHelper.isFirebaseConfigured(this)) {
            binding.cardFirebaseWarning.setVisibility(View.VISIBLE);
            binding.btnSubmitAuth.setEnabled(false);
            binding.btnForgotPassword.setEnabled(false);
            return;
        }

        authRepository = new AuthRepository();
        checkExistingSession();
    }

    private void setupModeToggle() {
        binding.toggleAuthMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            registerMode = checkedId == R.id.btnModeRegister;
            clearMessagesAndErrors();
            binding.tilDisplayName.setVisibility(registerMode ? View.VISIBLE : View.GONE);
            binding.tilConfirmPassword.setVisibility(registerMode ? View.VISIBLE : View.GONE);
            binding.tvRegisterNotice.setVisibility(registerMode ? View.VISIBLE : View.GONE);
            binding.btnForgotPassword.setVisibility(registerMode ? View.GONE : View.VISIBLE);
            binding.btnSubmitAuth.setText(registerMode
                    ? getString(R.string.action_register)
                    : getString(R.string.action_sign_in));
        });
    }

    private void setupActions() {
        binding.btnSubmitAuth.setOnClickListener(v -> {
            if (authRepository == null) {
                return;
            }
            if (registerMode) {
                attemptRegistration();
            } else {
                attemptSignIn();
            }
        });

        binding.btnForgotPassword.setOnClickListener(v -> {
            if (authRepository == null) {
                return;
            }
            clearMessagesAndErrors();
            String email = getText(binding.etEmail);
            String emailError = InputValidators.validateEmail(email);
            if (emailError != null) {
                binding.tilEmail.setError(emailError);
                return;
            }
            setLoading(true);
            authRepository.sendPasswordReset(email, new ResultCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    setLoading(false);
                    binding.tvAuthSuccess.setText("Password reset email sent to " + email.trim() + ".");
                    binding.tvAuthSuccess.setVisibility(View.VISIBLE);
                }

                @Override
                public void onError(String message) {
                    setLoading(false);
                    showError(message);
                }
            });
        });
    }

    private void checkExistingSession() {
        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        setLoading(true);
        authRepository.loadOrCreateStaffAccount(currentUser, currentUser.getDisplayName(), new ResultCallback<StaffAccount>() {
            @Override
            public void onSuccess(StaffAccount account) {
                setLoading(false);
                routeForStaffAccount(account);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError("Signed-in session check failed: " + message);
            }
        });
    }

    private void attemptSignIn() {
        clearMessagesAndErrors();
        String email = getText(binding.etEmail);
        String password = getText(binding.etPassword);

        boolean valid = true;
        String emailError = InputValidators.validateEmail(email);
        if (emailError != null) {
            binding.tilEmail.setError(emailError);
            valid = false;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError("Password is required.");
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        authRepository.signIn(email, password, new ResultCallback<StaffAccount>() {
            @Override
            public void onSuccess(StaffAccount account) {
                setLoading(false);
                routeForStaffAccount(account);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void attemptRegistration() {
        clearMessagesAndErrors();
        String displayName = getText(binding.etDisplayName);
        String email = getText(binding.etEmail);
        String password = getText(binding.etPassword);
        String confirmPassword = getText(binding.etConfirmPassword);

        boolean valid = true;
        String nameError = InputValidators.validateRequiredName(displayName, "Staff full name");
        if (nameError != null) {
            binding.tilDisplayName.setError(nameError);
            valid = false;
        }
        String emailError = InputValidators.validateEmail(email);
        if (emailError != null) {
            binding.tilEmail.setError(emailError);
            valid = false;
        }
        String passwordError = InputValidators.validatePassword(password);
        if (passwordError != null) {
            binding.tilPassword.setError(passwordError);
            valid = false;
        }
        String confirmError = InputValidators.validateConfirmPassword(password, confirmPassword);
        if (confirmError != null) {
            binding.tilConfirmPassword.setError(confirmError);
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        authRepository.registerStaff(displayName, email, password, new ResultCallback<StaffAccount>() {
            @Override
            public void onSuccess(StaffAccount account) {
                setLoading(false);
                routeForStaffAccount(account);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void routeForStaffAccount(StaffAccount account) {
        AuthorizationEvaluator.AccessState accessState = AuthorizationEvaluator.evaluate(true, account);
        Intent intent;
        if (AuthorizationEvaluator.hasLibraryDataAccess(accessState)) {
            intent = new Intent(this, MainActivity.class);
        } else {
            intent = new Intent(this, AccessStatusActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void clearMessagesAndErrors() {
        binding.tilDisplayName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tvAuthError.setVisibility(View.GONE);
        binding.tvAuthSuccess.setVisibility(View.GONE);
    }

    private void showError(String message) {
        binding.tvAuthError.setText(message);
        binding.tvAuthError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitAuth.setEnabled(!loading);
        binding.btnForgotPassword.setEnabled(!loading);
        binding.btnModeSignIn.setEnabled(!loading);
        binding.btnModeRegister.setEnabled(!loading);
    }

    private String getText(com.google.android.material.textfield.TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString() : "";
    }
}
