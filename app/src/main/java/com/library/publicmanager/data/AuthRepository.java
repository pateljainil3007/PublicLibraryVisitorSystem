package com.library.publicmanager.data;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;
import com.library.publicmanager.domain.InputValidators;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles Firebase Authentication and the signed-in user's {@code users/{uid}} profile.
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
        signInWithFallbackName(email, password, null, callback);
    }

    private void signInWithFallbackName(
            String email,
            String password,
            String fallbackDisplayName,
            ResultCallback<StaffAccount> callback) {
        String normalizedEmail = InputValidators.safeTrim(email);
        auth.signInWithEmailAndPassword(normalizedEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        callback.onError("Account sign-in did not return an authenticated session.");
                        return;
                    }
                    String preferredName = (fallbackDisplayName != null && !fallbackDisplayName.isEmpty())
                            ? fallbackDisplayName
                            : user.getDisplayName();
                    loadOrCreateStaffAccount(user, preferredName, callback);
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Authentication failed. Please try again.")));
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
                        callback.onError("Account was created, but user session is unavailable.");
                        return;
                    }
                    UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                            .setDisplayName(trimmedName)
                            .build();
                    user.updateProfile(profileUpdate)
                            .addOnCompleteListener(task -> ensurePendingProfile(user, trimmedName, callback));
                })
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthException
                            && "ERROR_EMAIL_ALREADY_IN_USE".equals(((FirebaseAuthException) e).getErrorCode())) {
                        signInWithFallbackName(trimmedEmail, password, trimmedName, callback);
                        return;
                    }
                    callback.onError(ErrorMapper.map(e, "Authentication failed. Please try again."));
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
        DocumentReference ref = firestore.collection(FirestoreCollections.USERS).document(user.getUid());
        ref.get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        StaffAccount account = snapshot.toObject(StaffAccount.class);
                        if (account == null) {
                            callback.onError("Unable to verify user authorization.");
                            return;
                        }
                        if (account.getUid() == null || account.getUid().isEmpty()) {
                            account.setUid(snapshot.getId());
                        }
                        if (account.getEmail() == null || account.getEmail().isEmpty()) {
                            account.setEmail(user.getEmail() != null ? user.getEmail() : "");
                        }
                        if (account.getDisplayName() == null || account.getDisplayName().isEmpty()) {
                            account.setDisplayName(resolveDisplayName(user, fallbackDisplayName));
                        }
                        callback.onSuccess(account);
                    } else {
                        ensurePendingProfile(user, fallbackDisplayName, callback);
                    }
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Unable to verify user authorization.")));
    }

    private void ensurePendingProfile(
            FirebaseUser user,
            String preferredDisplayName,
            ResultCallback<StaffAccount> callback) {
        String uid = user.getUid();
        String email = user.getEmail() != null ? user.getEmail() : "";
        String cleanName = resolveDisplayName(user, preferredDisplayName);
        Timestamp now = Timestamp.now();

        Map<String, Object> doc = new HashMap<>();
        doc.put("uid", uid);
        doc.put("email", email);
        doc.put("displayName", cleanName);
        doc.put("role", UserRole.PENDING.getValue());
        doc.put("createdAt", now);
        doc.put("updatedAt", now);

        firestore.collection(FirestoreCollections.USERS)
                .document(uid)
                .set(doc)
                .addOnSuccessListener(unused -> {
                    StaffAccount created = new StaffAccount(uid, cleanName, email, UserRole.PENDING);
                    created.setCreatedAt(now);
                    created.setUpdatedAt(now);
                    callback.onSuccess(created);
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to create pending user profile.")));
    }

    public ListenerRegistration observeStaffAccount(String uid, StaffAccountListener listener) {
        final boolean[] ensuredPendingProfile = {false};
        return firestore.collection(FirestoreCollections.USERS)
                .document(uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Unable to verify user authorization."));
                        return;
                    }
                    if (snapshot == null || !snapshot.exists()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null && !ensuredPendingProfile[0]) {
                            ensuredPendingProfile[0] = true;
                            ensurePendingProfile(user, user.getDisplayName(), new ResultCallback<StaffAccount>() {
                                @Override
                                public void onSuccess(StaffAccount created) {
                                    listener.onAccountChanged(created);
                                }

                                @Override
                                public void onError(String message) {
                                    listener.onError(message);
                                }
                            });
                        } else {
                            listener.onAccountChanged(null);
                        }
                        return;
                    }
                    StaffAccount account = snapshot.toObject(StaffAccount.class);
                    if (account != null) {
                        if (account.getUid() == null || account.getUid().isEmpty()) {
                            account.setUid(snapshot.getId());
                        }
                        FirebaseUser current = auth.getCurrentUser();
                        if (current != null && current.getUid().equals(uid)) {
                            if (account.getEmail() == null || account.getEmail().isEmpty()) {
                                account.setEmail(current.getEmail() != null ? current.getEmail() : "");
                            }
                            if (account.getDisplayName() == null || account.getDisplayName().isEmpty()) {
                                account.setDisplayName(resolveDisplayName(current, null));
                            }
                        }
                    }
                    listener.onAccountChanged(account);
                });
    }

    public void sendPasswordReset(String email, ResultCallback<Void> callback) {
        auth.sendPasswordResetEmail(InputValidators.safeTrim(email))
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to send password reset email.")));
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
        return "User";
    }
}
