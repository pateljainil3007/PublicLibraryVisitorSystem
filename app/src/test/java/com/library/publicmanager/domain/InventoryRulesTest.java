package com.library.publicmanager.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;

import org.junit.Test;

import java.time.LocalDate;

public class InventoryRulesTest {

    @Test
    public void checkoutEligibility_blocksArchivedOrOutOfStock() {
        Visitor activeVisitor = new Visitor();
        activeVisitor.setArchived(false);

        Visitor archivedVisitor = new Visitor();
        archivedVisitor.setArchived(true);

        Book availableBook = new Book();
        availableBook.setTitle("Test Book");
        availableBook.setTotalCopies(2);
        availableBook.setAvailableCopies(1);
        availableBook.setArchived(false);

        Book emptyBook = new Book();
        emptyBook.setTitle("Checked Out Book");
        emptyBook.setTotalCopies(2);
        emptyBook.setAvailableCopies(0);
        emptyBook.setArchived(false);

        Book archivedBook = new Book();
        archivedBook.setTitle("Old Book");
        archivedBook.setTotalCopies(1);
        archivedBook.setAvailableCopies(1);
        archivedBook.setArchived(true);

        assertNull(InventoryRules.validateCheckoutEligibility(activeVisitor, availableBook, "2026-11-20", "2026-12-04"));
        assertNotNull(InventoryRules.validateCheckoutEligibility(archivedVisitor, availableBook, "2026-11-20", "2026-12-04"));
        assertNotNull(InventoryRules.validateCheckoutEligibility(activeVisitor, emptyBook, "2026-11-20", "2026-12-04"));
        assertNotNull(InventoryRules.validateCheckoutEligibility(activeVisitor, archivedBook, "2026-11-20", "2026-12-04"));
    }

    @Test
    public void returnTransition_preventsDoubleReturnAndCapacityOverflow() {
        LocalDate today = LocalDate.of(2026, 11, 29);

        Loan activeLoan = new Loan();
        activeLoan.setStatus(Loan.STATUS_ACTIVE);
        activeLoan.setCheckoutDate("2026-11-20");

        Loan returnedLoan = new Loan();
        returnedLoan.setStatus(Loan.STATUS_RETURNED);
        returnedLoan.setCheckoutDate("2026-11-20");

        Book bookWithOutCopy = new Book();
        bookWithOutCopy.setTotalCopies(3);
        bookWithOutCopy.setAvailableCopies(2);

        Book bookAlreadyFull = new Book();
        bookAlreadyFull.setTotalCopies(3);
        bookAlreadyFull.setAvailableCopies(3);

        assertNull(InventoryRules.validateReturnTransition(activeLoan, bookWithOutCopy, "2026-11-29", today));
        assertNotNull(InventoryRules.validateReturnTransition(returnedLoan, bookWithOutCopy, "2026-11-29", today));
        assertNotNull(InventoryRules.validateReturnTransition(activeLoan, bookAlreadyFull, "2026-11-29", today));
    }

    @Test
    public void totalCopyAdjustment_recomputesAvailableCopiesSafely() {
        assertEquals(4, InventoryRules.computeAvailableCopiesAfterTotalChange(5, 1));
        assertEquals(0, InventoryRules.computeAvailableCopiesAfterTotalChange(2, 2));
    }

    @Test(expected = IllegalArgumentException.class)
    public void totalCopyAdjustment_throwsWhenLowerThanBorrowed() {
        InventoryRules.computeAvailableCopiesAfterTotalChange(1, 2);
    }
}
