package com.library.publicmanager.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pure Java input validation helpers shared across UI forms and unit tests.
 */
public final class InputValidators {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_ALLOWED_CHARS = Pattern.compile("^[0-9+()\\-\\s.]{7,25}$");
    private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final LocalDate MIN_BIRTH_DATE = LocalDate.of(1900, 1, 1);
    private static final int MIN_PUBLICATION_YEAR = 1450;

    private InputValidators() {
    }

    public static String validateRequiredName(String value, String fieldLabel) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return fieldLabel + " is required.";
        }
        if (trimmed.length() < 2) {
            return fieldLabel + " must be at least 2 characters.";
        }
        if (trimmed.length() > 120) {
            return fieldLabel + " must be 120 characters or fewer.";
        }
        return null;
    }

    public static String validateStaffFullName(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "Full name is required.";
        }
        if (trimmed.length() > 80) {
            return "Full name must be 80 characters or fewer.";
        }
        return null;
    }

    public static String validateEmail(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "Email address is required.";
        }
        if (trimmed.length() > 160 || !EMAIL_PATTERN.matcher(trimmed).matches()) {
            return "Enter a valid email address.";
        }
        return null;
    }

    public static String validatePassword(String value) {
        if (value == null || value.isEmpty()) {
            return "Password is required.";
        }
        if (value.length() < 6) {
            return "Password must be at least 6 characters.";
        }
        return null;
    }

    public static String validateConfirmPassword(String password, String confirmPassword) {
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Please confirm your password.";
        }
        if (!confirmPassword.equals(password)) {
            return "Passwords do not match.";
        }
        return null;
    }

    public static String validatePhone(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "Phone number is required.";
        }
        if (!PHONE_ALLOWED_CHARS.matcher(trimmed).matches()) {
            return "Phone number contains invalid characters.";
        }
        String digits = normalizePhoneDigits(trimmed);
        if (digits.length() < 7 || digits.length() > 15) {
            return "Phone number must contain between 7 and 15 digits.";
        }
        return null;
    }

    public static String validateDateOfBirth(String isoDate, LocalDate today) {
        String trimmed = safeTrim(isoDate);
        if (trimmed.isEmpty()) {
            return "Date of birth is required.";
        }
        LocalDate parsed = parseIsoDate(trimmed);
        if (parsed == null) {
            return "Use YYYY-MM-DD format for date of birth.";
        }
        if (parsed.isAfter(today)) {
            return "Date of birth cannot be in the future.";
        }
        if (parsed.isBefore(MIN_BIRTH_DATE)) {
            return "Date of birth must be on or after 1900-01-01.";
        }
        return null;
    }

    public static String validateAddress(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "Address is required.";
        }
        if (trimmed.length() < 5) {
            return "Enter a complete street or mailing address.";
        }
        if (trimmed.length() > 250) {
            return "Address must be 250 characters or fewer.";
        }
        return null;
    }

    public static String validateIsbnOrCatalog(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "ISBN or catalog number is required.";
        }
        if (trimmed.length() < 3 || trimmed.length() > 40) {
            return "ISBN or catalog number must be 3 to 40 characters.";
        }
        return null;
    }

    public static String validateCategory(String value) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            return "Category is required.";
        }
        if (trimmed.length() > 60) {
            return "Category must be 60 characters or fewer.";
        }
        return null;
    }

    public static String validateOptionalPublicationYear(String rawYear, int currentYear) {
        String trimmed = safeTrim(rawYear);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            int year = Integer.parseInt(trimmed);
            if (year < MIN_PUBLICATION_YEAR || year > currentYear + 1) {
                return "Publication year must be between " + MIN_PUBLICATION_YEAR + " and " + (currentYear + 1) + ".";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Publication year must be a valid 4-digit year.";
        }
    }

    public static String validateOptionalPublicationYear(String rawYear) {
        return validateOptionalPublicationYear(rawYear, Year.now().getValue());
    }

    public static String validateTotalCopies(String rawTotal, int currentlyBorrowedCopies) {
        String trimmed = safeTrim(rawTotal);
        if (trimmed.isEmpty()) {
            return "Total copies is required.";
        }
        try {
            int total = Integer.parseInt(trimmed);
            if (total < 1) {
                return "Total copies must be at least 1.";
            }
            if (total > 10000) {
                return "Total copies cannot exceed 10,000.";
            }
            if (total < currentlyBorrowedCopies) {
                return "Total copies cannot be lower than currently borrowed copies (" + currentlyBorrowedCopies + ").";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Total copies must be a whole number.";
        }
    }

    public static String validateAvailableCopies(String rawAvailable, int totalCopies) {
        String trimmed = safeTrim(rawAvailable);
        if (trimmed.isEmpty()) {
            return "Available copies is required.";
        }
        try {
            int available = Integer.parseInt(trimmed);
            if (available < 0) {
                return "Available copies cannot be negative.";
            }
            if (available > totalCopies) {
                return "Available copies cannot exceed total copies (" + totalCopies + ").";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Available copies must be a whole number.";
        }
    }

    public static String validateNonNegativeAmount(String rawAmount, String fieldLabel) {
        String trimmed = safeTrim(rawAmount);
        if (trimmed.isEmpty()) {
            return fieldLabel + " is required.";
        }
        try {
            BigDecimal amount = new BigDecimal(trimmed);
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                return fieldLabel + " cannot be negative.";
            }
            if (amount.compareTo(new BigDecimal("100000")) > 0) {
                return fieldLabel + " cannot exceed 100,000.";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Enter a valid numeric amount for " + fieldLabel.toLowerCase(Locale.ROOT) + ".";
        }
    }

    public static String validateLoanDates(String checkoutIso, String dueIso) {
        LocalDate checkout = parseIsoDate(safeTrim(checkoutIso));
        if (checkout == null) {
            return "Checkout date must use YYYY-MM-DD format.";
        }
        LocalDate due = parseIsoDate(safeTrim(dueIso));
        if (due == null) {
            return "Due date must use YYYY-MM-DD format.";
        }
        if (due.isBefore(checkout)) {
            return "Due date cannot be earlier than checkout date.";
        }
        return null;
    }

    public static String validateReturnDate(String checkoutIso, String returnIso, LocalDate today) {
        LocalDate checkout = parseIsoDate(safeTrim(checkoutIso));
        LocalDate returned = parseIsoDate(safeTrim(returnIso));
        if (checkout == null || returned == null) {
            return "Dates must use YYYY-MM-DD format.";
        }
        if (returned.isBefore(checkout)) {
            return "Return date cannot be earlier than checkout date.";
        }
        if (returned.isAfter(today)) {
            return "Return date cannot be in the future.";
        }
        return null;
    }

    public static String validateDefaultLoanDays(String rawDays) {
        String trimmed = safeTrim(rawDays);
        if (trimmed.isEmpty()) {
            return "Default loan period is required.";
        }
        try {
            int days = Integer.parseInt(trimmed);
            if (days < 1 || days > 180) {
                return "Default loan period must be between 1 and 180 days.";
            }
            return null;
        } catch (NumberFormatException ex) {
            return "Enter a whole number of days.";
        }
    }

    public static LocalDate parseIsoDate(String value) {
        if (value == null || !ISO_DATE_PATTERN.matcher(value).matches()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public static String normalizeText(String value) {
        return safeTrim(value).toLowerCase(Locale.ROOT);
    }

    public static String normalizePhoneDigits(String phone) {
        if (phone == null) {
            return "";
        }
        return phone.replaceAll("[^0-9]", "");
    }

    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
