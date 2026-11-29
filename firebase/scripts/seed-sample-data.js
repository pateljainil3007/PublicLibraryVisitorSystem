/**
 * Safely and idempotently seeds realistic fictional sample records for visitors, books, and loans.
 * Never overwrites or duplicates existing records.
 *
 * Usage:
 *   set GOOGLE_APPLICATION_CREDENTIALS=path/to/service-account.json
 *   node seed-sample-data.js
 */

const admin = require("firebase-admin");

function isoDaysOffset(daysOffset) {
  const d = new Date();
  d.setUTCHours(0, 0, 0, 0);
  d.setUTCDate(d.getUTCDate() + daysOffset);
  return d.toISOString().slice(0, 10);
}

async function main() {
  if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    console.error("Error: GOOGLE_APPLICATION_CREDENTIALS must point to a Firebase service account JSON key.");
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
  });

  const db = admin.firestore();
  const now = admin.firestore.FieldValue.serverTimestamp();
  const dailyRate = 5.0;

  const visitors = [
    {
      id: "sample_visitor_01",
      fullName: "Alex Rivera",
      phone: "555-0101",
      dateOfBirth: "1991-04-12",
      email: "alex.rivera@example.org",
      address: "120 Maple Grove Ave, Springfield",
    },
    {
      id: "sample_visitor_02",
      fullName: "Clara Bennett",
      phone: "555-0102",
      dateOfBirth: "1986-09-23",
      email: "clara.bennett@example.org",
      address: "44 Cedar Brook Rd, Springfield",
    },
    {
      id: "sample_visitor_03",
      fullName: "Samuel Okafor",
      phone: "555-0103",
      dateOfBirth: "1978-11-05",
      email: "samuel.okafor@example.com",
      address: "718 Oakridge Terrace, Springfield",
    },
    {
      id: "sample_visitor_04",
      fullName: "Elena Kowalski",
      phone: "555-0104",
      dateOfBirth: "2001-02-17",
      email: "elena.kowalski@example.net",
      address: "905 Birchwood Ln, Apt 3B, Springfield",
    },
    {
      id: "sample_visitor_05",
      fullName: "Marcus Chen",
      phone: "555-0105",
      dateOfBirth: "1964-07-30",
      email: "marcus.chen@example.org",
      address: "310 Riverfront Pkwy, Springfield",
    },
  ];

  const books = [
    { id: "sample_book_01", title: "The Public Square: Civic Spaces in History", author: "Claire Whitfield", isbnOrCatalog: "978-0-00-000101-4", category: "History", publicationYear: 2019, totalCopies: 3, availableCopies: 2, purchasePrice: 495.0 },
    { id: "sample_book_02", title: "Practical Backyard Gardening", author: "Thomas Linden", isbnOrCatalog: "978-0-00-000102-1", category: "Non-Fiction", publicationYear: 2021, totalCopies: 2, availableCopies: 1, purchasePrice: 350.0 },
    { id: "sample_book_03", title: "Introduction to Community Astronomy", author: "Dr. Nadia Farouk", isbnOrCatalog: "978-0-00-000103-8", category: "Science", publicationYear: 2023, totalCopies: 1, availableCopies: 0, purchasePrice: 625.0 },
    { id: "sample_book_04", title: "Lanterns Over Harbor Street", author: "Julian Vance", isbnOrCatalog: "978-0-00-000104-5", category: "Fiction", publicationYear: 2020, totalCopies: 4, availableCopies: 3, purchasePrice: 299.0 },
    { id: "sample_book_05", title: "Everyday Java & Software Craft", author: "Hannah Cho", isbnOrCatalog: "978-0-00-000105-2", category: "Technology", publicationYear: 2022, totalCopies: 2, availableCopies: 2, purchasePrice: 795.0 },
    { id: "sample_book_06", title: "Field Guide to Woodland Birds", author: "Arthur Pendelton", isbnOrCatalog: "978-0-00-000106-9", category: "Reference", publicationYear: 2018, totalCopies: 2, availableCopies: 2, purchasePrice: 540.0 },
    { id: "sample_book_07", title: "Stories from the Cedar Valley", author: "Miriam Solis", isbnOrCatalog: "978-0-00-000107-6", category: "Children", publicationYear: 2024, totalCopies: 5, availableCopies: 5, purchasePrice: 245.0 },
    { id: "sample_book_08", title: "Civic Architecture & Public Spaces", author: "Owen Gallagher", isbnOrCatalog: "978-0-00-000108-3", category: "Arts", publicationYear: 2016, totalCopies: 2, availableCopies: 2, purchasePrice: 680.0 },
  ];

  const loans = [
    {
      id: "sample_loan_01",
      visitorId: "sample_visitor_01", visitorNameSnapshot: "Alex Rivera", visitorEmailSnapshot: "alex.rivera@example.org",
      bookId: "sample_book_01", bookTitleSnapshot: "The Public Square: Civic Spaces in History", bookCatalogSnapshot: "978-0-00-000101-4",
      purchasePriceSnapshot: 495.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-4), dueDate: isoDaysOffset(10), returnDate: null,
      status: "active", estimatedOverdueChargeAtReturn: null, notes: "Example active loan within due window.",
      returnedByUid: null,
    },
    {
      id: "sample_loan_02",
      visitorId: "sample_visitor_02", visitorNameSnapshot: "Clara Bennett", visitorEmailSnapshot: "clara.bennett@example.org",
      bookId: "sample_book_02", bookTitleSnapshot: "Practical Backyard Gardening", bookCatalogSnapshot: "978-0-00-000102-1",
      purchasePriceSnapshot: 350.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-19), dueDate: isoDaysOffset(-5), returnDate: null,
      status: "active", estimatedOverdueChargeAtReturn: null, notes: "Example overdue loan (5 days past due).",
      returnedByUid: null,
    },
    {
      id: "sample_loan_03",
      visitorId: "sample_visitor_03", visitorNameSnapshot: "Samuel Okafor", visitorEmailSnapshot: "samuel.okafor@example.com",
      bookId: "sample_book_03", bookTitleSnapshot: "Introduction to Community Astronomy", bookCatalogSnapshot: "978-0-00-000103-8",
      purchasePriceSnapshot: 625.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-26), dueDate: isoDaysOffset(-12), returnDate: null,
      status: "active", estimatedOverdueChargeAtReturn: null, notes: "Example overdue loan; last available copy checked out.",
      returnedByUid: null,
    },
    {
      id: "sample_loan_04",
      visitorId: "sample_visitor_04", visitorNameSnapshot: "Elena Kowalski", visitorEmailSnapshot: "elena.kowalski@example.net",
      bookId: "sample_book_04", bookTitleSnapshot: "Lanterns Over Harbor Street", bookCatalogSnapshot: "978-0-00-000104-5",
      purchasePriceSnapshot: 299.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-14), dueDate: isoDaysOffset(0), returnDate: null,
      status: "active", estimatedOverdueChargeAtReturn: null, notes: "Example active loan due today.",
      returnedByUid: null,
    },
    {
      id: "sample_loan_05",
      visitorId: "sample_visitor_01", visitorNameSnapshot: "Alex Rivera", visitorEmailSnapshot: "alex.rivera@example.org",
      bookId: "sample_book_05", bookTitleSnapshot: "Everyday Java & Software Craft", bookCatalogSnapshot: "978-0-00-000105-2",
      purchasePriceSnapshot: 795.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-32), dueDate: isoDaysOffset(-18), returnDate: isoDaysOffset(-20),
      status: "returned", estimatedOverdueChargeAtReturn: 0.0, notes: "Example completed loan returned before due date.",
      returnedByUid: "seed-script",
    },
    {
      id: "sample_loan_06",
      visitorId: "sample_visitor_05", visitorNameSnapshot: "Marcus Chen", visitorEmailSnapshot: "marcus.chen@example.org",
      bookId: "sample_book_06", bookTitleSnapshot: "Field Guide to Woodland Birds", bookCatalogSnapshot: "978-0-00-000106-9",
      purchasePriceSnapshot: 540.0, dailyOverdueRateSnapshot: dailyRate,
      checkoutDate: isoDaysOffset(-40), dueDate: isoDaysOffset(-26), returnDate: isoDaysOffset(-23),
      status: "returned", estimatedOverdueChargeAtReturn: 15.0, notes: "Example completed loan returned 3 days late.",
      returnedByUid: "seed-script",
    },
  ];

  const batch = db.batch();
  let added = 0;
  let skipped = 0;

  for (const v of visitors) {
    const ref = db.collection("visitors").doc(v.id);
    if ((await ref.get()).exists) {
      skipped++;
      continue;
    }
    batch.set(ref, {
      fullName: v.fullName,
      fullNameNormalized: v.fullName.toLowerCase(),
      phone: v.phone,
      phoneNormalized: v.phone.replace(/[^0-9]/g, ""),
      dateOfBirth: v.dateOfBirth,
      email: v.email,
      emailNormalized: v.email.toLowerCase(),
      address: v.address,
      archived: false,
      sampleData: true,
      createdAt: now,
      updatedAt: now,
      createdByUid: "seed-script",
      updatedByUid: "seed-script",
    });
    added++;
  }

  for (const b of books) {
    const ref = db.collection("books").doc(b.id);
    if ((await ref.get()).exists) {
      skipped++;
      continue;
    }
    batch.set(ref, {
      title: b.title,
      titleNormalized: b.title.toLowerCase(),
      author: b.author,
      authorNormalized: b.author.toLowerCase(),
      isbnOrCatalog: b.isbnOrCatalog,
      isbnNormalized: b.isbnOrCatalog.toLowerCase(),
      category: b.category,
      publicationYear: b.publicationYear,
      totalCopies: b.totalCopies,
      availableCopies: b.availableCopies,
      purchasePrice: b.purchasePrice,
      archived: false,
      sampleData: true,
      createdAt: now,
      updatedAt: now,
      createdByUid: "seed-script",
      updatedByUid: "seed-script",
    });
    added++;
  }

  for (const l of loans) {
    const ref = db.collection("loans").doc(l.id);
    if ((await ref.get()).exists) {
      skipped++;
      continue;
    }
    batch.set(ref, {
      visitorId: l.visitorId,
      visitorNameSnapshot: l.visitorNameSnapshot,
      visitorEmailSnapshot: l.visitorEmailSnapshot,
      bookId: l.bookId,
      bookTitleSnapshot: l.bookTitleSnapshot,
      bookCatalogSnapshot: l.bookCatalogSnapshot,
      purchasePriceSnapshot: l.purchasePriceSnapshot,
      dailyOverdueRateSnapshot: l.dailyOverdueRateSnapshot,
      checkoutDate: l.checkoutDate,
      dueDate: l.dueDate,
      returnDate: l.returnDate,
      status: l.status,
      notes: l.notes,
      estimatedOverdueChargeAtReturn: l.estimatedOverdueChargeAtReturn,
      sampleData: true,
      checkoutByUid: "seed-script",
      returnedByUid: l.returnedByUid,
      createdAt: now,
      updatedAt: now,
    });
    added++;
  }

  if (added > 0) {
    await batch.commit();
  }
  console.log(`Sample seed finished: added ${added} record(s), skipped ${skipped} existing record(s).`);
  process.exit(0);
}

main().catch((err) => {
  console.error("Failed to seed sample data:", err);
  process.exit(1);
});
