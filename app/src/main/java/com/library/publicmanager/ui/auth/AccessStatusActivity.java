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
import com.library.publicmanager.databinding.ActivityAccessStatusBinding;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.main.MainActivity;

/**
 * Shown whenever a signed-in user is awaiting administrator approval or has had access rejected/revoked.
 * Observes {@code staffAccounts/{uid}} in real time and transitions to {@link MainActivity} once approved.
 */
public class AccessStatusActivity extends AppCompatActivity {

    private ActivityAccessStatusBinding binding;
    private AuthRepository authRepository;
    private ListenerRegistration statusRegistration;
    private boolean navigatedToMain = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAccessStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository();
        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            returnToSignIn();
            return;
        }

        binding.tvStaffName.setText(user.getDisplayName() != null && !user.getDisplayName().isEmpty()
                ? user.getDisplayName()
                : "Library Staff Account");
        binding.tvStaffEmail.setText(user.getEmail() != null ? user.getEmail() : "");
        binding.tvStaffUid.setText(user.getUid());
        updateSetupNotice(user.getUid());

        binding.btnCopyUid.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("UID", user.getUid());
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "UID copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        binding.btnRefreshStatus.setOnClickListener(v -> refreshNow(user));
        binding.btnSignOutStatus.setOnClickListener(v -> {
            authRepository.signOut();
            returnToSignIn();
        });

        startListening(user);
    }

    private void updateSetupNotice(String uid) {
        binding.tvFirstTimeSetupNotice.setText(
                "An administrator can approve your request from Staff Approvals & Access. For the first administrator only, set role = \"admin\" and status = \"approved\" on Firestore document staffAccounts/" + uid + "."
        );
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
        if (account.getDisplayName() != null && !account.getDisplayName().isEmpty()) {
            binding.tvStaffName.setText(account.getDisplayName());
        }
        if (account.getEmail() != null && !account.getEmail().isEmpty()) {
            binding.tvStaffEmail.setText(account.getEmail());
        }
        String uid = account.getUid() != null ? account.getUid() : authRepository.getCurrentUser() != null ? authRepository.getCurrentUser().getUid() : "";
        if (!uid.isEmpty()) {
            binding.tvStaffUid.setText(uid);
            updateSetupNotice(uid);
        }

        if (account.getReviewNote() != null && !account.getReviewNote().trim().isEmpty()) {
            binding.tvReviewNote.setText("Administrator note: " + account.getReviewNote());
            binding.tvReviewNote.setVisibility(View.VISIBLE);
        } else {
            binding.tvReviewNote.setVisibility(View.GONE);
        }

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
                    "ACCESS REVOKED",
                    R.color.status_error_bg,
                    R.color.status_error_fg);
            binding.tvStatusTitle.setText("Access Revoked");
            binding.tvStatusMessage.setText(
                    "An administrator has revoked your access to library records. Contact a library administrator if you believe this was a mistake.");
        } else if (state == AuthorizationEvaluator.AccessState.REJECTED) {
            UiFormatters.styleBadge(
                    binding.tvStatusBadge,
                    "REQUEST DECLINED",
                    R.color.status_error_bg,
                    R.color.status_error_fg);
            binding.tvStatusTitle.setText("Access Request Declined");
            binding.tvStatusMessage.setText(
                    "An administrator declined your request to access library records. Contact a library administrator if you need your request reviewed.");
        } else {
            UiFormatters.styleBadge(
                    binding.tvStatusBadge,
                    "Pending Approval",
                    R.color.status_warning_bg,
                    R.color.status_warning_fg);
            binding.tvStatusTitle.setText("Authorization Required");
            binding.tvStatusMessage.setText(
                    "Your account is signed in, but an administrator must authorize your access before you can view or manage customer records.");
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
