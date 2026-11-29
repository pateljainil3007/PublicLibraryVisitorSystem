package com.library.publicmanager.data;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.domain.InputValidators;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles Firebase Authentication and the signed-in user's {@code staffAccounts} profile.
 */
public class AuthRepository {

    public interface StaffAccountListener {
        void onAccountChanged(StaffAccount account);

        void onError(String message);
    }

    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;

    public AuthRepository() {
        this(FirebaseAuth.getInstance(), FirebaseFirestore.getInstance());
    }

    public AuthRepository(FirebaseAuth auth, FirebaseFirestore firestore) {
        this.auth = auth;
        this.firestore = firestore;
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public void signIn(String email, String password, ResultCallback<StaffAccount> callback) {
        String normalizedEmail = InputValidators.safeTrim(email);
        auth.signInWithEmailAndPassword(normalizedEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        callback.onError("Sign-in did not return an authenticated user.");
                        return;
                    }
                    loadOrCreateStaffAccount(user, user.getDisplayName(), callback);
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to sign in.")));
    }

    public void registerStaff(
            String displayName,
            String email,
            String password,
            ResultCallback<StaffAccount> callback) {
        String trimmedName = InputValidators.safeTrim(displayName);
        String trimmedEmail = InputValidators.safeTrim(email);

        auth.createUserWithEmailAndPassword(trimmedEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        callback.onError("Account registration did not return an authenticated user.");
                        return;
                    }
                    UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                            .setDisplayName(trimmedName)
                            .build();
                    user.updateProfile(profileUpdate)
                            .addOnCompleteListener(task -> createPendingStaffProfile(user, trimmedName, callback));
                })
                .addOnFailureListener(e -> {
                    if (isEmailAlreadyInUse(e)) {
                        signIn(trimmedEmail, password, callback);
                        return;
                    }
                    callback.onError(ErrorMapper.map(e, "Failed to register staff account."));
                });
    }

    public void loadOrCreateStaffAccount(
            FirebaseUser user,
            String fallbackDisplayName,
            ResultCallback<StaffAccount> callback) {
        if (user == null) {
            callback.onError("No signed-in user found.");
            return;
        }
        DocumentReference ref = firestore.collection(FirestoreCollections.STAFF_ACCOUNTS).document(user.getUid());
        ref.get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        StaffAccount account = snapshot.toObject(StaffAccount.class);
                        if (account == null) {
                            callback.onError("Unable to read staff profile document.");
                            return;
                        }
                        if (account.getUid() == null) {
                            account.setUid(user.getUid());
                        }
                        callback.onSuccess(account);
                    } else {
                        String name = resolveDisplayName(user, fallbackDisplayName);
                        createPendingStaffProfile(user, name, callback);
                    }
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Unable to verify staff approval status.")));
    }

    private void createPendingStaffProfile(
            FirebaseUser user,
            String displayName,
            ResultCallback<StaffAccount> callback) {
        String uid = user.getUid();
        String email = user.getEmail() != null ? user.getEmail() : "";
        String cleanName = resolveDisplayName(user, displayName);
        Timestamp now = Timestamp.now();

        Map<String, Object> doc = new HashMap<>();
        doc.put("uid", uid);
        doc.put("displayName", cleanName);
        doc.put("email", email);
        doc.put("role", StaffAccount.ROLE_STAFF);
        doc.put("status", StaffAccount.STATUS_PENDING);
        doc.put("reviewedByUid", null);
        doc.put("reviewedByEmail", null);
        doc.put("reviewNote", null);
        doc.put("createdAt", now);
        doc.put("updatedAt", now);
        doc.put("reviewedAt", null);

        firestore.collection(FirestoreCollections.STAFF_ACCOUNTS)
                .document(uid)
                .set(doc)
                .addOnSuccessListener(unused -> {
                    StaffAccount created = new StaffAccount(
                            uid,
                            cleanName,
                            email,
                            StaffAccount.ROLE_STAFF,
                            StaffAccount.STATUS_PENDING);
                    created.setCreatedAt(now);
                    created.setUpdatedAt(now);
                    callback.onSuccess(created);
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to create pending staff profile.")));
    }

    public ListenerRegistration observeStaffAccount(String uid, StaffAccountListener listener) {
        return firestore.collection(FirestoreCollections.STAFF_ACCOUNTS)
                .document(uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Error checking staff approval status."));
                        return;
                    }
                    if (snapshot == null || !snapshot.exists()) {
                        listener.onAccountChanged(null);
                        return;
                    }
                    StaffAccount account = snapshot.toObject(StaffAccount.class);
                    if (account != null && account.getUid() == null) {
                        account.setUid(snapshot.getId());
                    }
                    listener.onAccountChanged(account);
                });
    }

    public void sendPasswordReset(String email, ResultCallback<Void> callback) {
        auth.sendPasswordResetEmail(InputValidators.safeTrim(email))
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Unable to send password reset email.")));
    }

    public void refreshAuthTokenIfSignedIn() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            user.getIdToken(true);
        }
    }

    public void signOut() {
        auth.signOut();
    }

    private String resolveDisplayName(FirebaseUser user, String preferred) {
        String candidate = InputValidators.safeTrim(preferred);
        if (!candidate.isEmpty()) {
            return candidate;
        }
        String profileName = InputValidators.safeTrim(user.getDisplayName());
        if (!profileName.isEmpty()) {
            return profileName;
        }
        String email = InputValidators.safeTrim(user.getEmail());
        int atIndex = email.indexOf('@');
        if (atIndex > 0) {
            return email.substring(0, atIndex);
        }
        return "Library Staff";
    }

    private boolean isEmailAlreadyInUse(Exception error) {
        return error instanceof FirebaseAuthException
                && "ERROR_EMAIL_ALREADY_IN_USE".equals(((FirebaseAuthException) error).getErrorCode());
    }
}
