package com.library.publicmanager.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;

import org.junit.Test;

public class AuthorizationEvaluatorTest {

    @Test
    public void evaluate_unauthenticatedReturnsUnauthenticatedWithNoAccess() {
        StaffAccount admin = new StaffAccount("u1", "Admin", "admin@example.org", UserRole.ADMIN);

        AuthorizationEvaluator.AccessState state = AuthorizationEvaluator.evaluate(false, admin);
        assertEquals(AuthorizationEvaluator.AccessState.UNAUTHENTICATED, state);
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(state));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(state));
    }

    @Test
    public void evaluate_pendingAndRevokedHaveNoLibraryAccess() {
        StaffAccount pending = new StaffAccount("u1", "S1", "s1@example.org", UserRole.PENDING);
        StaffAccount revoked = new StaffAccount("u2", "A1", "a1@example.org", UserRole.REVOKED);

        assertEquals(AuthorizationEvaluator.AccessState.PENDING_APPROVAL, AuthorizationEvaluator.evaluate(true, null));
        assertEquals(AuthorizationEvaluator.AccessState.PENDING_APPROVAL, AuthorizationEvaluator.evaluate(true, pending));
        assertEquals(AuthorizationEvaluator.AccessState.REVOKED, AuthorizationEvaluator.evaluate(true, revoked));

        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, pending)));
        assertFalse(AuthorizationEvaluator.hasLibraryDataAccess(AuthorizationEvaluator.evaluate(true, revoked)));
        assertFalse(AuthorizationEvaluator.hasAdminAccess(AuthorizationEvaluator.evaluate(true, revoked)));
    }

    @Test
    public void evaluate_approvedStaffAndAdminPermissions() {
        StaffAccount staff = new StaffAccount("u1", "Staff", "staff@example.org", UserRole.STAFF);
        StaffAccount admin = new StaffAccount("u2", "Admin", "admin@example.org", UserRole.ADMIN);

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
    public void validateAdminRoleChange_blocksSelfModificationAndAllowsValidChanges() {
        StaffAccount adminSelf = new StaffAccount("admin1", "Admin", "admin@example.org", UserRole.ADMIN);
        StaffAccount targetStaff = new StaffAccount("staff2", "Staff", "staff@example.org", UserRole.PENDING);

        assertFalse(AuthorizationEvaluator.validateAdminRoleChange(
                "admin1", adminSelf, UserRole.REVOKED).isValid());

        assertFalse(AuthorizationEvaluator.validateAdminRoleChange(
                "admin1", targetStaff, null).isValid());

        assertTrue(AuthorizationEvaluator.validateAdminRoleChange(
                "admin1", targetStaff, UserRole.STAFF).isValid());
        assertTrue(AuthorizationEvaluator.validateAdminRoleChange(
                "admin1", targetStaff, UserRole.ADMIN).isValid());
        assertTrue(AuthorizationEvaluator.validateAdminRoleChange(
                "admin1", targetStaff, UserRole.REVOKED).isValid());
    }

    @Test
    public void userRole_parsesValuesAndDefaultsUnknownToPending() {
        assertEquals(UserRole.ADMIN, UserRole.fromValue("ADMIN"));
        assertEquals(UserRole.STAFF, UserRole.fromValue("staff"));
        assertEquals(UserRole.REVOKED, UserRole.fromValue("revoked"));
        assertEquals(UserRole.PENDING, UserRole.fromValue("unknown_role"));
        assertEquals(UserRole.PENDING, UserRole.fromValue(null));

        assertTrue(UserRole.ADMIN.isAuthorized());
        assertTrue(UserRole.STAFF.isAuthorized());
        assertFalse(UserRole.PENDING.isAuthorized());
        assertFalse(UserRole.REVOKED.isAuthorized());
    }
}
