package com.library.publicmanager.ui.auth;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;
import com.library.publicmanager.databinding.ActivityAccessStatusBinding;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.ui.common.ThemeManager;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.common.WindowInsetsHelper;
import com.library.publicmanager.ui.main.MainActivity;

/**
 * Shown whenever a signed-in user is in {@code pending} or {@code revoked} role.
 * Observes {@code users/{uid}} in real time and transitions to {@link MainActivity} once approved.
 */
public class AccessStatusActivity extends AppCompatActivity {

    private ActivityAccessStatusBinding binding;
    private AuthRepository authRepository;
    private ListenerRegistration statusRegistration;
    private boolean navigatedToMain = false;
    private String currentUid = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAccessStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyScreenInsets(
                this,
                binding.layoutTopStatusHeader,
                binding.bottomActionBar,
                binding.scrollContent);

        authRepository = new AuthRepository();
        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            returnToSignIn();
            return;
        }

        currentUid = user.getUid();
        StaffAccount initial = new StaffAccount(
                currentUid,
                user.getDisplayName() != null ? user.getDisplayName() : "",
                user.getEmail() != null ? user.getEmail() : "",
                UserRole.PENDING);
        renderStatus(initial);

        binding.btnThemeToggle.setIconResource(ThemeManager.getToggleIconRes(this));
        binding.btnThemeToggle.setText(ThemeManager.isDarkModeActive(this) ? "Light" : "Dark");
        binding.btnThemeToggle.setOnClickListener(v -> ThemeManager.toggleDarkMode(this));

        binding.btnCopyUid.setOnClickListener(v -> copyUidToClipboard());
        binding.btnRefreshStatus.setOnClickListener(v -> refreshNow(user));
        binding.btnSignOutStatus.setOnClickListener(v -> {
            authRepository.signOut();
            returnToSignIn();
        });

        startListening(user);
    }

    private void copyUidToClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("User UID", currentUid));
            Toast.makeText(this, "User UID copied", Toast.LENGTH_SHORT).show();
        }
    }

    private void startListening(FirebaseUser user) {
        binding.progressStatus.setVisibility(View.VISIBLE);
        statusRegistration = authRepository.observeStaffAccount(user.getUid(), new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                binding.progressStatus.setVisibility(View.GONE);
                binding.tvStatusError.setVisibility(View.GONE);
                if (account == null) {
                    refreshNow(user);
                    return;
                }
                renderStatus(account);
            }

            @Override
            public void onError(String message) {
                binding.progressStatus.setVisibility(View.GONE);
                binding.tvStatusError.setText(message);
                binding.tvStatusError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void refreshNow(FirebaseUser user) {
        binding.progressStatus.setVisibility(View.VISIBLE);
        binding.tvStatusError.setVisibility(View.GONE);
        authRepository.loadOrCreateStaffAccount(user, user.getDisplayName(), new ResultCallback<StaffAccount>() {
            @Override
            public void onSuccess(StaffAccount account) {
                binding.progressStatus.setVisibility(View.GONE);
                renderStatus(account);
            }

            @Override
            public void onError(String message) {
                binding.progressStatus.setVisibility(View.GONE);
                binding.tvStatusError.setText(message);
                binding.tvStatusError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderStatus(StaffAccount account) {
        String name = (account.getDisplayName() != null && !account.getDisplayName().isEmpty())
                ? account.getDisplayName()
                : "—";
        String email = account.getEmail() != null ? account.getEmail() : "";
        String uid = (account.getUid() != null && !account.getUid().isEmpty()) ? account.getUid() : currentUid;
        currentUid = uid;

        UserRole role = account.getUserRole();
        binding.tvStaffName.setText("Name: " + name);
        binding.tvStaffEmail.setText("Email: " + email);
        binding.tvAccountStatusLine.setText("Status: " + role.getLabel());
        binding.tvAccountUid.setText("UID: " + uid);

        AuthorizationEvaluator.AccessState state = AuthorizationEvaluator.evaluate(true, account);
        if (AuthorizationEvaluator.hasLibraryDataAccess(state)) {
            if (!navigatedToMain) {
                navigatedToMain = true;
                authRepository.refreshAuthTokenIfSignedIn();
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
            return;
        }

        if (state == AuthorizationEvaluator.AccessState.REVOKED) {
            UiFormatters.styleBadge(
                    binding.tvStatusBadge,
                    UserRole.REVOKED.getBadgeText(),
                    R.color.status_error_bg,
                    R.color.status_error_fg);
            binding.tvStatusTitle.setText("Access Revoked");
            binding.tvStatusMessage.setText(
                    "Your account access to library records has been revoked. Contact an administrator if this is unexpected.");
            binding.cardFirstTimeSetup.setVisibility(View.GONE);
        } else {
            UiFormatters.styleBadge(
                    binding.tvStatusBadge,
                    UserRole.PENDING.getBadgeText(),
                    R.color.status_warning_bg,
                    R.color.status_warning_fg);
            binding.tvStatusTitle.setText("Authorization Required");
            binding.tvStatusMessage.setText(
                    "Your account is signed in, but an administrator must authorize your access before you can view or manage library records.");
            binding.tvFirstTimeSetup.setText(
                    "First-time setup: An admin can approve you from the User Management screen, "
                            + "or for the initial admin, set role = \"admin\" on Firestore document users/"
                            + uid + ".");
            binding.cardFirstTimeSetup.setVisibility(View.VISIBLE);
        }
    }

    private void returnToSignIn() {
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (statusRegistration != null) {
            statusRegistration.remove();
        }
        super.onDestroy();
    }
}
