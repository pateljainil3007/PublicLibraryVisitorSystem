package com.library.publicmanager.domain;

import com.library.publicmanager.data.model.StaffAccount;

/**
 * Pure authorization evaluation and transition checks for staff accounts.
 * Note: UI routing mirrors these checks for usability, while Firestore Security Rules
 * enforce all permissions authoritatively on the backend.
 */
public final class AuthorizationEvaluator {

    public enum AccessState {
        UNAUTHENTICATED,
        PENDING_APPROVAL,
        REJECTED,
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
        if (account == null || account.getStatus() == null) {
            return AccessState.PENDING_APPROVAL;
        }
        String status = account.getStatus();
        if (StaffAccount.STATUS_APPROVED.equals(status)) {
            if (StaffAccount.ROLE_ADMIN.equals(account.getRole())) {
                return AccessState.APPROVED_ADMIN;
            }
            return AccessState.APPROVED_STAFF;
        }
        if (StaffAccount.STATUS_REJECTED.equals(status)) {
            return AccessState.REJECTED;
        }
        if (StaffAccount.STATUS_REVOKED.equals(status)) {
            return AccessState.REVOKED;
        }
        return AccessState.PENDING_APPROVAL;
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
    public static ValidationResult validateAdminAccountChange(
            String actingAdminUid,
            StaffAccount targetAccount,
            String newStatus,
            String newRole) {
        if (actingAdminUid == null || actingAdminUid.trim().isEmpty()) {
            return ValidationResult.error("Signed-in administrator identity is missing.");
        }
        if (targetAccount == null || targetAccount.getUid() == null) {
            return ValidationResult.error("Target staff account is missing.");
        }
        if (actingAdminUid.equals(targetAccount.getUid())) {
            return ValidationResult.error("Administrators cannot modify their own role or approval status.");
        }
        if (!isValidRole(newRole)) {
            return ValidationResult.error("Unsupported staff role.");
        }
        if (!isValidReviewTargetStatus(newStatus)) {
            return ValidationResult.error("Unsupported target status.");
        }
        return ValidationResult.valid();
    }

    public static boolean isValidRole(String role) {
        return StaffAccount.ROLE_STAFF.equals(role) || StaffAccount.ROLE_ADMIN.equals(role);
    }

    public static boolean isValidReviewTargetStatus(String status) {
        return StaffAccount.STATUS_APPROVED.equals(status)
                || StaffAccount.STATUS_REJECTED.equals(status)
                || StaffAccount.STATUS_REVOKED.equals(status);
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
