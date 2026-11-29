package com.library.publicmanager.domain;

import com.google.firebase.Timestamp;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Produces clearly tagged, deterministic fictional sample data for demonstration purposes.
 * Uses RFC 2606 example domains and reserved fictional 555-01xx telephone numbers.
 * Never includes real personal information or credentials.
 */
public final class SampleDataFactory {

    private SampleDataFactory() {
    }

    public static List<Visitor> createSampleVisitors(String adminUid, Timestamp now) {
        List<Visitor> visitors = new ArrayList<>();
        visitors.add(makeVisitor(
                "sample_visitor_01",
                "Alex Rivera",
                "555-0101",
                "1991-04-12",
                "alex.rivera@example.org",
                "120 Maple Grove Ave, Springfield",
                adminUid,
                now));
        visitors.add(makeVisitor(
                "sample_visitor_02",
                "Clara Bennett",
                "555-0102",
                "1986-09-23",
                "clara.bennett@example.org",
                "44 Cedar Brook Rd, Springfield",
                adminUid,
                now));
        visitors.add(makeVisitor(
                "sample_visitor_03",
                "Samuel Okafor",
                "555-0103",
                "1978-11-05",
                "samuel.okafor@example.com",
                "718 Oakridge Terrace, Springfield",
                adminUid,
                now));
        visitors.add(makeVisitor(
                "sample_visitor_04",
                "Elena Kowalski",
                "555-0104",
                "2001-02-17",
                "elena.kowalski@example.net",
                "905 Birchwood Ln, Apt 3B, Springfield",
                adminUid,
                now));
        visitors.add(makeVisitor(
                "sample_visitor_05",
                "Marcus Chen",
                "555-0105",
                "1964-07-30",
                "marcus.chen@example.org",
                "310 Riverfront Pkwy, Springfield",
                adminUid,
                now));
        return visitors;
    }

    public static List<Book> createSampleBooks(String adminUid, Timestamp now) {
        List<Book> books = new ArrayList<>();
        // Note: sample_book_01 has 1 active loan (sample_loan_01), so 3 total / 2 available.
        books.add(makeBook("sample_book_01", "The Public Square: Civic Spaces in History", "Claire Whitfield",
                "978-0-00-000101-4", "History", 2019, 3, 2, 495.00, adminUid, now));
        // Note: sample_book_02 has 1 active overdue loan (sample_loan_02), so 2 total / 1 available.
        books.add(makeBook("sample_book_02", "Practical Backyard Gardening", "Thomas Linden",
                "978-0-00-000102-1", "Non-Fiction", 2021, 2, 1, 350.00, adminUid, now));
        // Note: sample_book_03 has 1 active overdue loan (sample_loan_03), so 1 total / 0 available.
        books.add(makeBook("sample_book_03", "Introduction to Community Astronomy", "Dr. Nadia Farouk",
                "978-0-00-000103-8", "Science", 2023, 1, 0, 625.00, adminUid, now));
        // Note: sample_book_04 has 1 active loan (sample_loan_04), so 4 total / 3 available.
        books.add(makeBook("sample_book_04", "Lanterns Over Harbor Street", "Julian Vance",
                "978-0-00-000104-5", "Fiction", 2020, 4, 3, 299.00, adminUid, now));
        books.add(makeBook("sample_book_05", "Everyday Java & Software Craft", "Hannah Cho",
                "978-0-00-000105-2", "Technology", 2022, 2, 2, 795.00, adminUid, now));
        books.add(makeBook("sample_book_06", "Field Guide to Woodland Birds", "Arthur Pendelton",
                "978-0-00-000106-9", "Reference", 2018, 2, 2, 540.00, adminUid, now));
        books.add(makeBook("sample_book_07", "Stories from the Cedar Valley", "Miriam Solis",
                "978-0-00-000107-6", "Children", 2024, 5, 5, 245.00, adminUid, now));
        books.add(makeBook("sample_book_08", "Civic Architecture & Public Spaces", "Owen Gallagher",
                "978-0-00-000108-3", "Arts", 2016, 2, 2, 680.00, adminUid, now));
        return books;
    }

    public static List<Loan> createSampleLoans(String adminUid, LocalDate today, LendingConfig config, Timestamp now) {
        double rate = config != null ? config.getDailyOverdueRate() : LendingConfig.DEFAULT_DAILY_OVERDUE_RATE;
        List<Loan> loans = new ArrayList<>();

        // Active, within due date
        loans.add(makeLoan(
                "sample_loan_01",
                "sample_visitor_01", "Alex Rivera", "alex.rivera@example.org",
                "sample_book_01", "The Public Square: Civic Spaces in History", "978-0-00-000101-4",
                495.00, rate,
                today.minusDays(4).toString(), today.plusDays(10).toString(), null,
                Loan.STATUS_ACTIVE, null,
                "Example active loan within due window.",
                adminUid, null, now));

        // Active, 5 days overdue
        loans.add(makeLoan(
                "sample_loan_02",
                "sample_visitor_02", "Clara Bennett", "clara.bennett@example.org",
                "sample_book_02", "Practical Backyard Gardening", "978-0-00-000102-1",
                350.00, rate,
                today.minusDays(19).toString(), today.minusDays(5).toString(), null,
                Loan.STATUS_ACTIVE, null,
                "Example overdue loan (5 days past due).",
                adminUid, null, now));

        // Active, 12 days overdue (all copies out)
        loans.add(makeLoan(
                "sample_loan_03",
                "sample_visitor_03", "Samuel Okafor", "samuel.okafor@example.com",
                "sample_book_03", "Introduction to Community Astronomy", "978-0-00-000103-8",
                625.00, rate,
                today.minusDays(26).toString(), today.minusDays(12).toString(), null,
                Loan.STATUS_ACTIVE, null,
                "Example overdue loan; last available copy checked out.",
                adminUid, null, now));

        // Active, due today
        loans.add(makeLoan(
                "sample_loan_04",
                "sample_visitor_04", "Elena Kowalski", "elena.kowalski@example.net",
                "sample_book_04", "Lanterns Over Harbor Street", "978-0-00-000104-5",
                299.00, rate,
                today.minusDays(14).toString(), today.toString(), null,
                Loan.STATUS_ACTIVE, null,
                "Example active loan due today.",
                adminUid, null, now));

        // Returned on time
        loans.add(makeLoan(
                "sample_loan_05",
                "sample_visitor_01", "Alex Rivera", "alex.rivera@example.org",
                "sample_book_05", "Everyday Java & Software Craft", "978-0-00-000105-2",
                795.00, rate,
                today.minusDays(32).toString(), today.minusDays(18).toString(), today.minusDays(20).toString(),
                Loan.STATUS_RETURNED, 0.0,
                "Example completed loan returned before due date.",
                adminUid, adminUid, now));

        // Returned 3 days late
        loans.add(makeLoan(
                "sample_loan_06",
                "sample_visitor_05", "Marcus Chen", "marcus.chen@example.org",
                "sample_book_06", "Field Guide to Woodland Birds", "978-0-00-000106-9",
                540.00, rate,
                today.minusDays(40).toString(), today.minusDays(26).toString(), today.minusDays(23).toString(),
                Loan.STATUS_RETURNED, Math.round(3 * rate * 100.0) / 100.0,
                "Example completed loan returned 3 days late.",
                adminUid, adminUid, now));

        return loans;
    }

    private static Visitor makeVisitor(
            String id,
            String fullName,
            String phone,
            String dob,
            String email,
            String address,
            String adminUid,
            Timestamp now) {
        Visitor v = new Visitor();
        v.setId(id);
        v.setFullName(fullName);
        v.setFullNameNormalized(InputValidators.normalizeText(fullName));
        v.setPhone(phone);
        v.setPhoneNormalized(InputValidators.normalizePhoneDigits(phone));
        v.setDateOfBirth(dob);
        v.setEmail(email);
        v.setEmailNormalized(InputValidators.normalizeText(email));
        v.setAddress(address);
        v.setArchived(false);
        v.setSampleData(true);
        v.setCreatedAt(now);
        v.setUpdatedAt(now);
        v.setCreatedByUid(adminUid);
        v.setUpdatedByUid(adminUid);
        return v;
    }

    private static Book makeBook(
            String id,
            String title,
            String author,
            String isbn,
            String category,
            Integer publicationYear,
            int totalCopies,
            int availableCopies,
            double purchasePrice,
            String adminUid,
            Timestamp now) {
        Book b = new Book();
        b.setId(id);
        b.setTitle(title);
        b.setTitleNormalized(InputValidators.normalizeText(title));
        b.setAuthor(author);
        b.setAuthorNormalized(InputValidators.normalizeText(author));
        b.setIsbnOrCatalog(isbn);
        b.setIsbnNormalized(InputValidators.normalizeText(isbn));
        b.setCategory(category);
        b.setPublicationYear(publicationYear);
        b.setTotalCopies(totalCopies);
        b.setAvailableCopies(availableCopies);
        b.setPurchasePrice(purchasePrice);
        b.setArchived(false);
        b.setSampleData(true);
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        b.setCreatedByUid(adminUid);
        b.setUpdatedByUid(adminUid);
        return b;
    }

    private static Loan makeLoan(
            String id,
            String visitorId,
            String visitorName,
            String visitorEmail,
            String bookId,
            String bookTitle,
            String bookCatalog,
            double purchasePrice,
            double dailyRate,
            String checkoutDate,
            String dueDate,
            String returnDate,
            String status,
            Double estimatedOverdueAtReturn,
            String notes,
            String checkoutByUid,
            String returnedByUid,
            Timestamp now) {
        Loan loan = new Loan();
        loan.setId(id);
        loan.setVisitorId(visitorId);
        loan.setVisitorNameSnapshot(visitorName);
        loan.setVisitorEmailSnapshot(visitorEmail);
        loan.setBookId(bookId);
        loan.setBookTitleSnapshot(bookTitle);
        loan.setBookCatalogSnapshot(bookCatalog);
        loan.setPurchasePriceSnapshot(purchasePrice);
        loan.setDailyOverdueRateSnapshot(dailyRate);
        loan.setCheckoutDate(checkoutDate);
        loan.setDueDate(dueDate);
        loan.setReturnDate(returnDate);
        loan.setStatus(status);
        loan.setEstimatedOverdueChargeAtReturn(estimatedOverdueAtReturn);
        loan.setNotes(notes);
        loan.setSampleData(true);
        loan.setCheckoutByUid(checkoutByUid);
        loan.setReturnedByUid(returnedByUid);
        loan.setCreatedAt(now);
        loan.setUpdatedAt(now);
        return loan;
    }
}
