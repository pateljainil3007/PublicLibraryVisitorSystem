package com.library.publicmanager.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.library.publicmanager.data.model.StaffAccount;

import org.junit.Test;

public class AuthorizationEvaluatorTest {

    @Test
    public void evaluate_unauthenticatedReturnsUnauthenticatedWithNoAccess() {
        StaffAccount approvedAdmin = new StaffAccount("u1", "Admin", "admin@example.org",
                StaffAccount.ROLE_ADMIN, StaffAccount.STATUS_APPROVED);

        AuthorizationEvaluator.AccessState state = AuthorizationEvaluator.evaluate(false, approvedAdmin);
        assertEquals(AuthorizationEvaluator.AccessState.UNAUTHENTICATED, state);
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(state));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(state));
    }

    @Test
    public void evaluate_pendingAndRejectedAndRevokedHaveNoLibraryAccess() {
        StaffAccount pending = new StaffAccount("u1", "S1", "s1@example.org",
                StaffAccount.ROLE_STAFF, StaffAccount.STATUS_PENDING);
        StaffAccount pendingAdmin = new StaffAccount("u4", "A2", "a2@example.org",
                StaffAccount.ROLE_ADMIN, StaffAccount.STATUS_PENDING);
        StaffAccount rejected = new StaffAccount("u2", "S2", "s2@example.org",
                StaffAccount.ROLE_STAFF, StaffAccount.STATUS_REJECTED);
        StaffAccount revokedAdmin = new StaffAccount("u3", "A1", "a1@example.org",
                StaffAccount.ROLE_ADMIN, StaffAccount.STATUS_REVOKED);

        assertEquals(AuthorizationEvaluator.AccessState.PENDING_APPROVAL, AuthorizationEvaluator.evaluate(true, null));
        assertEquals(AuthorizationEvaluator.AccessState.PENDING_APPROVAL, AuthorizationEvaluator.evaluate(true, pending));
        assertEquals(AuthorizationEvaluator.AccessState.PENDING_APPROVAL, AuthorizationEvaluator.evaluate(true, pendingAdmin));
        assertEquals(AuthorizationEvaluator.AccessState.REJECTED, AuthorizationEvaluator.evaluate(true, rejected));
        assertEquals(AuthorizationEvaluator.AccessState.REVOKED, AuthorizationEvaluator.evaluate(true, revokedAdmin));

        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, pending)));
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, pendingAdmin)));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(AuthorizationEvaluator.evaluate(true, pendingAdmin)));
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, rejected)));
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, revokedAdmin)));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(AuthorizationEvaluator.evaluate(true, revokedAdmin)));
    }

    @Test
    public void evaluate_approvedStaffAndAdminPermissions() {
        StaffAccount staff = new StaffAccount("u1", "Staff", "staff@example.org",
                StaffAccount.ROLE_STAFF, StaffAccount.STATUS_APPROVED);
        StaffAccount admin = new StaffAccount("u2", "Admin", "admin@example.org",
                StaffAccount.ROLE_ADMIN, StaffAccount.STATUS_APPROVED);

        AuthorizationEvaluator.AccessState staffState = AuthorizationEvaluator.evaluate(true, staff);
        assertEquals(AuthorizationEvaluator.AccessState.APPROVED_STAFF, staffState);
        assertTrue(AuthorizationEvaluator.hasLibraryDataAccess(staffState));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(staffState));

        AuthorizationEvaluator.AccessState adminState = AuthorizationEvaluator.evaluate(true, admin);
        assertEquals(AuthorizationEvaluator.AccessState.APPROVED_ADMIN, adminState);
        assertTrue(AuthorizationEvaluator.hasLibraryDataAccess(adminState));
        assertTrue(AuthorizationEvaluator.hasAdminAccess(adminState));
    }

    @Test
    public void validateAdminAccountChange_blocksSelfModificationAndInvalidValues() {
        StaffAccount adminSelf = new StaffAccount("admin1", "Admin", "admin@example.org",
                StaffAccount.ROLE_ADMIN, StaffAccount.STATUS_APPROVED);
        StaffAccount targetStaff = new StaffAccount("staff2", "Staff", "staff@example.org",
                StaffAccount.ROLE_STAFF, StaffAccount.STATUS_PENDING);

        assertFalse(AuthorizationEvaluator.validateAdminAccountChange(
                "admin1", adminSelf, StaffAccount.STATUS_REVOKED, StaffAccount.ROLE_STAFF).isValid());

        assertFalse(AuthorizationEvaluator.validateAdminAccountChange(
                "admin1", targetStaff, StaffAccount.STATUS_APPROVED, "superuser").isValid());

        assertFalse(AuthorizationEvaluator.validateAdminAccountChange(
                "admin1", targetStaff, "deleted", StaffAccount.ROLE_STAFF).isValid());

        assertTrue(AuthorizationEvaluator.validateAdminAccountChange(
                "admin1", targetStaff, StaffAccount.STATUS_APPROVED, StaffAccount.ROLE_STAFF).isValid());
    }
}
