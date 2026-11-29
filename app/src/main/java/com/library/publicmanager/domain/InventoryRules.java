package com.library.publicmanager.domain;

import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;

import java.time.LocalDate;

/**
 * Enforces valid book inventory adjustments, checkout prerequisites, and loan state transitions.
 */
public final class InventoryRules {

    private InventoryRules() {
    }

    public static String validateCheckoutEligibility(
            Visitor visitor,
            Book book,
            String checkoutDateIso,
            String dueDateIso) {
        if (visitor == null) {
            return "Select a visitor before recording a loan.";
        }
        if (visitor.isArchived()) {
            return "Archived visitors cannot check out books. Restore the visitor record first.";
        }
        if (book == null) {
            return "Select an available book before recording a loan.";
        }
        if (book.isArchived()) {
            return "Archived books cannot be checked out. Restore the catalog item first.";
        }
        if (book.getAvailableCopies() <= 0) {
            return "No available copies remain for \"" + book.getTitle() + "\".";
        }
        return InputValidators.validateLoanDates(checkoutDateIso, dueDateIso);
    }

    public static String validateReturnTransition(Loan loan, Book book, String returnDateIso, LocalDate today) {
        if (loan == null) {
            return "Loan record not found.";
        }
        if (!loan.isActive()) {
            return "This loan has already been marked as returned.";
        }
        String dateError = InputValidators.validateReturnDate(loan.getCheckoutDate(), returnDateIso, today);
        if (dateError != null) {
            return dateError;
        }
        if (book != null && book.getAvailableCopies() >= book.getTotalCopies()) {
            return "Book inventory already equals total copies (" + book.getTotalCopies() + "). Verify catalog inventory before returning.";
        }
        return null;
    }

    public static int computeAvailableCopiesAfterTotalChange(int newTotalCopies, int currentlyBorrowedCopies) {
        if (newTotalCopies < currentlyBorrowedCopies) {
            throw new IllegalArgumentException(
                    "Total copies (" + newTotalCopies + ") cannot be less than currently borrowed copies (" + currentlyBorrowedCopies + ").");
        }
        return newTotalCopies - currentlyBorrowedCopies;
    }

    public static String validateArchiveVisitor(Visitor visitor, int activeLoansCount) {
        if (visitor == null) {
            return "Visitor record not found.";
        }
        if (!visitor.isArchived() && activeLoansCount > 0) {
            return "Cannot archive a visitor who currently has " + activeLoansCount + " active loan(s). Return borrowed books first.";
        }
        return null;
    }

    public static String validateArchiveBook(Book book, int activeLoansCount) {
        if (book == null) {
            return "Book record not found.";
        }
        if (!book.isArchived()) {
            if (activeLoansCount > 0 || book.getBorrowedCopies() > 0) {
                return "Cannot archive a book while copies are checked out.";
            }
        }
        return null;
    }
}
