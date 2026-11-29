package com.library.publicmanager.domain;

import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;

/**
 * Pure authorization evaluation and role-transition checks for staff accounts.
 * Mirrors {@code users/{uid}.role} semantics while Firestore Security Rules
 * enforce all permissions authoritatively on the backend.
 */
public final class AuthorizationEvaluator {

    public enum AccessState {
        UNAUTHENTICATED,
        PENDING_APPROVAL,
        REVOKED,
        APPROVED_STAFF,
        APPROVED_ADMIN
    }

    private AuthorizationEvaluator() {
    }

    /**
     * Evaluates the effective access state for the signed-in Firebase user and profile.
     */
    public static AccessState evaluate(boolean isAuthenticated, StaffAccount account) {
        if (!isAuthenticated) {
            return AccessState.UNAUTHENTICATED;
        }
        if (account == null) {
            return AccessState.PENDING_APPROVAL;
        }
        UserRole role = account.getUserRole();
        switch (role) {
            case ADMIN:
                return AccessState.APPROVED_ADMIN;
            case STAFF:
                return AccessState.APPROVED_STAFF;
            case REVOKED:
                return AccessState.REVOKED;
            case PENDING:
            default:
                return AccessState.PENDING_APPROVAL;
        }
    }

    public static boolean hasLibraryDataAccess(AccessState state) {
        return state == AccessState.APPROVED_STAFF || state == AccessState.APPROVED_ADMIN;
    }

    public static boolean hasAdminAccess(AccessState state) {
        return state == AccessState.APPROVED_ADMIN;
    }

    /**
     * Prevents an administrator from revoking or demoting their own account in the client UI,
     * reducing the risk of leaving the library without any active administrator.
     */
    public static ValidationResult validateAdminRoleChange(
            String actingAdminUid,
            StaffAccount targetAccount,
            UserRole newRole) {
        if (actingAdminUid == null || actingAdminUid.trim().isEmpty()) {
            return ValidationResult.error("Signed-in administrator identity is missing.");
        }
        if (targetAccount == null || targetAccount.getUid() == null) {
            return ValidationResult.error("Target user account is missing.");
        }
        if (actingAdminUid.equals(targetAccount.getUid())) {
            return ValidationResult.error("Administrators cannot modify their own role.");
        }
        if (newRole == null) {
            return ValidationResult.error("Select a valid role.");
        }
        return ValidationResult.valid();
    }

    public static final class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, message);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
