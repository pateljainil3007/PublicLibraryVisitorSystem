package com.library.publicmanager.domain;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;

public class InputValidatorsTest {

    @Test
    public void staffAuthValidators_matchRegistrationRules() {
        assertNull(InputValidators.validateStaffFullName("Jordan Taylor"));
        assertNotNull(InputValidators.validateStaffFullName("   "));

        assertNull(InputValidators.validatePassword("secret"));
        assertNotNull(InputValidators.validatePassword("12345"));

        assertNull(InputValidators.validateConfirmPassword("secret", "secret"));
        assertNotNull(InputValidators.validateConfirmPassword("secret", "different"));
    }

    @Test
    public void visitorValidators_acceptValidAndRejectInvalidInputs() {
        LocalDate today = LocalDate.of(2026, 11, 29);

        assertNull(InputValidators.validateRequiredName("Alex Rivera", "Full name"));
        assertNotNull(InputValidators.validateRequiredName("A", "Full name"));

        assertNull(InputValidators.validateEmail("alex.rivera@example.org"));
        assertNotNull(InputValidators.validateEmail("not-an-email"));

        assertNull(InputValidators.validatePhone("(555) 012-3456"));
        assertNotNull(InputValidators.validatePhone("123"));
        assertNotNull(InputValidators.validatePhone("555-CALL-NOW"));

        assertNull(InputValidators.validateDateOfBirth("1991-04-12", today));
        assertNotNull(InputValidators.validateDateOfBirth("2027-01-01", today));
        assertNotNull(InputValidators.validateDateOfBirth("1890-01-01", today));
        assertNotNull(InputValidators.validateDateOfBirth("12/04/1991", today));

        assertNull(InputValidators.validateAddress("120 Maple Grove Ave, Springfield"));
        assertNotNull(InputValidators.validateAddress("12"));
    }

    @Test
    public void bookValidators_enforceCopyBoundsAndOptionalYear() {
        assertNull(InputValidators.validateOptionalPublicationYear("", 2026));
        assertNull(InputValidators.validateOptionalPublicationYear("2022", 2026));
        assertNotNull(InputValidators.validateOptionalPublicationYear("1200", 2026));
        assertNotNull(InputValidators.validateOptionalPublicationYear("2050", 2026));

        assertNull(InputValidators.validateTotalCopies("5", 2));
        assertNotNull(InputValidators.validateTotalCopies("1", 2));
        assertNotNull(InputValidators.validateTotalCopies("0", 0));

        assertNull(InputValidators.validateAvailableCopies("0", 3));
        assertNull(InputValidators.validateAvailableCopies("3", 3));
        assertNotNull(InputValidators.validateAvailableCopies("-1", 3));
        assertNotNull(InputValidators.validateAvailableCopies("4", 3));

        assertNull(InputValidators.validateNonNegativeAmount("24.99", "Purchase price"));
        assertNull(InputValidators.validateNonNegativeAmount("0", "Purchase price"));
        assertNotNull(InputValidators.validateNonNegativeAmount("-1.00", "Purchase price"));
    }

    @Test
    public void loanDateValidators_enforceChronologicalOrder() {
        LocalDate today = LocalDate.of(2026, 11, 29);

        assertNull(InputValidators.validateLoanDates("2026-11-20", "2026-12-04"));
        assertNull(InputValidators.validateLoanDates("2026-11-20", "2026-11-20"));
        assertNotNull(InputValidators.validateLoanDates("2026-11-20", "2026-11-19"));

        assertNull(InputValidators.validateReturnDate("2026-11-20", "2026-11-29", today));
        assertNotNull(InputValidators.validateReturnDate("2026-11-20", "2026-11-18", today));
        assertNotNull(InputValidators.validateReturnDate("2026-11-20", "2026-12-01", today));
    }
}
