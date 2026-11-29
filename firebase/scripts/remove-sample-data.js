/**
 * Safely removes demonstration sample records (sampleData === true).
 * Preserves any sample visitor or book referenced by a real (non-sample) loan.
 *
 * Usage:
 *   set GOOGLE_APPLICATION_CREDENTIALS=path/to/service-account.json
 *   node remove-sample-data.js
 */

const admin = require("firebase-admin");

async function main() {
  if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    console.error("Error: GOOGLE_APPLICATION_CREDENTIALS must point to a Firebase service account JSON key.");
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
  });

  const db = admin.firestore();
  const [sampleLoans, realLoans, sampleBooks, sampleVisitors] = await Promise.all([
    db.collection("loans").where("sampleData", "==", true).get(),
    db.collection("loans").where("sampleData", "==", false).get(),
    db.collection("books").where("sampleData", "==", true).get(),
    db.collection("visitors").where("sampleData", "==", true).get(),
  ]);

  const protectedVisitorIds = new Set();
  const protectedBookIds = new Set();
  realLoans.forEach((doc) => {
    const data = doc.data();
    if (data.visitorId) protectedVisitorIds.add(data.visitorId);
    if (data.bookId) protectedBookIds.add(data.bookId);
  });

  const batch = db.batch();
  let removedLoans = 0;
  let removedBooks = 0;
  let removedVisitors = 0;
  let preserved = 0;

  sampleLoans.forEach((doc) => {
    batch.delete(doc.ref);
    removedLoans++;
  });

  sampleBooks.forEach((doc) => {
    if (protectedBookIds.has(doc.id)) {
      preserved++;
    } else {
      batch.delete(doc.ref);
      removedBooks++;
    }
  });

  sampleVisitors.forEach((doc) => {
    if (protectedVisitorIds.has(doc.id)) {
      preserved++;
    } else {
      batch.delete(doc.ref);
      removedVisitors++;
    }
  });

  if (removedLoans + removedBooks + removedVisitors > 0) {
    await batch.commit();
  }

  console.log(
    `Removed ${removedLoans} sample loans, ${removedBooks} sample books, ${removedVisitors} sample visitors. ` +
    `Preserved ${preserved} sample record(s) referenced by non-sample loans.`
  );
  process.exit(0);
}

main().catch((err) => {
  console.error("Failed to remove sample data:", err);
  process.exit(1);
});
