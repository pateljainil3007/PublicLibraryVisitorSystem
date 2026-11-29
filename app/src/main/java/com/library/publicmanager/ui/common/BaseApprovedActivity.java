package com.library.publicmanager.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AuthRepository;
import com.library.publicmanager.data.FirebaseConfigHelper;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.ui.auth.AccessStatusActivity;
import com.library.publicmanager.ui.auth.SignInActivity;

/**
 * Base activity for secondary screens that enforces signed-in approved staff access
 * in real time and redirects immediately if access is revoked.
 */
public abstract class BaseApprovedActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private ListenerRegistration staffReg;
    private String actingUid;
    private StaffAccount currentStaff;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        actingUid = user.getUid();
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        View topBar = findViewById(R.id.appBarLayout);
        if (topBar == null) {
            topBar = findViewById(R.id.toolbar);
        }
        View bottomBar = findViewById(R.id.bottomActionBar);
        View scrollView = findViewById(R.id.scrollContent);
        if (topBar != null || bottomBar != null || scrollView != null) {
            WindowInsetsHelper.applyScreenInsets(this, topBar, bottomBar, scrollView);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (authRepository == null || actingUid == null) {
            return;
        }
        staffReg = authRepository.observeStaffAccount(actingUid, new AuthRepository.StaffAccountListener() {
            @Override
            public void onAccountChanged(StaffAccount account) {
                AuthorizationEvaluator.AccessState state = AuthorizationEvaluator.evaluate(true, account);
                if (!AuthorizationEvaluator.hasLibraryDataAccess(state)) {
                    Toast.makeText(BaseApprovedActivity.this,
                            "Staff access is no longer active.", Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(BaseApprovedActivity.this, AccessStatusActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }
                currentStaff = account;
            }

            @Override
            public void onError(String message) {
                // Non-fatal transient error; Firestore Rules still enforce authorization on every call.
            }
        });
    }

    @Override
    protected void onStop() {
        if (staffReg != null) {
            staffReg.remove();
            staffReg = null;
        }
        super.onStop();
    }

    protected String getActingUid() {
        return actingUid != null ? actingUid : "";
    }

    protected StaffAccount getCurrentStaff() {
        return currentStaff;
    }

    private void redirectToSignIn() {
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
