package com.library.publicmanager.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.firebase.Timestamp;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SampleDataFactoryTest {

    @Test
    public void sampleRecords_areValidFictionalAndInventoryConsistent() {
        Timestamp now = Timestamp.now();
        LocalDate today = LocalDate.of(2026, 11, 29);
        LendingConfig config = LendingConfig.defaults();

        List<Visitor> visitors = SampleDataFactory.createSampleVisitors("admin_1", now);
        List<Book> books = SampleDataFactory.createSampleBooks("admin_1", now);
        List<Loan> loans = SampleDataFactory.createSampleLoans("admin_1", today, config, now);

        assertEquals(5, visitors.size());
        assertEquals(8, books.size());
        assertEquals(6, loans.size());

        for (Visitor v : visitors) {
            assertTrue(v.isSampleData());
            assertTrue(v.getId().startsWith("sample_visitor_"));
            assertTrue(v.getEmail().contains("@example."));
            assertTrue(v.getPhone().startsWith("555-01"));
            assertNull(InputValidators.validateRequiredName(v.getFullName(), "Full name"));
            assertNull(InputValidators.validateEmail(v.getEmail()));
            assertNull(InputValidators.validatePhone(v.getPhone()));
            assertNull(InputValidators.validateDateOfBirth(v.getDateOfBirth(), today));
            assertNull(InputValidators.validateAddress(v.getAddress()));
        }

        Map<String, Integer> activeSampleLoansPerBook = new HashMap<>();
        for (Loan l : loans) {
            assertTrue(l.isSampleData());
            assertTrue(l.getId().startsWith("sample_loan_"));
            assertNull(InputValidators.validateLoanDates(l.getCheckoutDate(), l.getDueDate()));
            if (l.isActive()) {
                activeSampleLoansPerBook.put(
                        l.getBookId(),
                        activeSampleLoansPerBook.getOrDefault(l.getBookId(), 0) + 1);
            }
        }

        for (Book b : books) {
            assertTrue(b.isSampleData());
            assertTrue(b.getId().startsWith("sample_book_"));
            assertNull(InputValidators.validateRequiredName(b.getTitle(), "Title"));
            assertNull(InputValidators.validateRequiredName(b.getAuthor(), "Author"));
            assertNull(InputValidators.validateIsbnOrCatalog(b.getIsbnOrCatalog()));
            assertNull(InputValidators.validateCategory(b.getCategory()));
            int expectedBorrowed = activeSampleLoansPerBook.getOrDefault(b.getId(), 0);
            assertEquals(expectedBorrowed, b.getBorrowedCopies());
        }
    }
}
