# Firestore Collections & Data Model

Calendar dates (`dateOfBirth`, `checkoutDate`, `dueDate`, `returnDate`) are stored as ISO-8601 `YYYY-MM-DD` strings so day-level due/overdue calculations are immune to device timezone shifts. Audit timestamps (`createdAt`, `updatedAt`, `reviewedAt`) use Firestore `Timestamp`.

---

## 1. `staffAccounts/{uid}`
Stores staff identity, role, and one-time approval/revocation status.

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `uid` | `string` | Yes | Must match document ID and `request.auth.uid` |
| `displayName` | `string` | Yes | 1–120 chars |
| `email` | `string` | Yes | Staff email address |
| `role` | `string` | Yes | `"staff"` or `"admin"` (self-create locked to `"staff"`) |
| `status` | `string` | Yes | `"pending"`, `"approved"`, `"rejected"`, or `"revoked"` (self-create locked to `"pending"`) |
| `reviewedByUid` | `string \| null` | No | Admin UID who approved/rejected/revoked |
| `reviewedByEmail` | `string \| null` | No | Admin email for audit trail |
| `reviewNote` | `string \| null` | No | Optional note entered by admin |
| `createdAt` | `Timestamp` | Yes | Account creation time |
| `updatedAt` | `Timestamp` | Yes | Last update time |
| `reviewedAt` | `Timestamp \| null` | No | Last approval/revocation time |

---

## 2. `visitors/{visitorId}`
Stores public library patron records. Accessible only to approved staff/admins.

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `fullName` | `string` | Yes | 2–120 chars |
| `fullNameNormalized` | `string` | Yes | Lowercase trimmed name for sorting/search |
| `phone` | `string` | Yes | Validated 7–15 digits |
| `phoneNormalized` | `string` | Yes | Digits only |
| `dateOfBirth` | `string` | Yes | `YYYY-MM-DD`, between `1900-01-01` and today |
| `email` | `string` | Yes | Valid email format |
| `emailNormalized` | `string` | Yes | Lowercase trimmed email |
| `address` | `string` | Yes | 5–250 chars |
| `archived` | `boolean` | Yes | `false` for active visitors; archived visitors cannot check out books |
| `sampleData` | `boolean` | Yes | `true` for demonstration records; `false` for real patrons |
| `createdAt` | `Timestamp` | Yes | Created timestamp |
| `updatedAt` | `Timestamp` | Yes | Updated timestamp |
| `createdByUid` | `string` | Yes | Staff UID who created the record |
| `updatedByUid` | `string` | Yes | Staff UID who last updated the record |

---

## 3. `books/{bookId}`
Stores catalog metadata, inventory copy counts, and catalog replacement purchase price.

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `title` | `string` | Yes | 2–200 chars |
| `titleNormalized` | `string` | Yes | Lowercase trimmed title |
| `author` | `string` | Yes | 2–150 chars |
| `authorNormalized` | `string` | Yes | Lowercase trimmed author |
| `isbnOrCatalog` | `string` | Yes | 3–40 chars |
| `isbnNormalized` | `string` | Yes | Lowercase trimmed identifier |
| `category` | `string` | Yes | Genre or classification (1–60 chars) |
| `publicationYear` | `integer \| null` | No | Optional; `1450`..`2100` |
| `totalCopies` | `integer` | Yes | `1..10000`; cannot be lowered below currently borrowed copies |
| `availableCopies` | `integer` | Yes | `0..totalCopies`; updated atomically on checkout/return |
| `purchasePrice` | `number` | Yes | `>= 0`; catalog reference price kept separate from overdue estimates |
| `archived` | `boolean` | Yes | Archived books cannot be checked out |
| `sampleData` | `boolean` | Yes | `true` for demonstration records; `false` for real catalog items |
| `createdAt` | `Timestamp` | Yes | Created timestamp |
| `updatedAt` | `Timestamp` | Yes | Updated timestamp |
| `createdByUid` | `string` | Yes | Staff UID |
| `updatedByUid` | `string` | Yes | Staff UID |

---

## 4. `loans/{loanId}`
Stores individual checkout/return transactions and snapshots at checkout time.

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `visitorId` | `string` | Yes | References `visitors/{visitorId}` |
| `visitorNameSnapshot` | `string` | Yes | Patron display name at checkout |
| `visitorEmailSnapshot` | `string` | Yes | Patron email at checkout |
| `bookId` | `string` | Yes | References `books/{bookId}` |
| `bookTitleSnapshot` | `string` | Yes | Book title at checkout |
| `bookCatalogSnapshot` | `string` | Yes | ISBN/catalog number at checkout |
| `purchasePriceSnapshot` | `number` | Yes | Book purchase price snapshot (never added to overdue fees) |
| `dailyOverdueRateSnapshot` | `number` | Yes | Daily overdue estimate rate captured at checkout |
| `checkoutDate` | `string` | Yes | `YYYY-MM-DD` |
| `dueDate` | `string` | Yes | `YYYY-MM-DD`, must be `>= checkoutDate` |
| `returnDate` | `string \| null` | No | `YYYY-MM-DD` when returned, `>= checkoutDate`, else `null` |
| `status` | `string` | Yes | `"active"` or `"returned"` (one-way transition) |
| `notes` | `string \| null` | No | Optional circulation note |
| `estimatedOverdueChargeAtReturn` | `number \| null` | No | Computed `overdueDays × dailyOverdueRateSnapshot` on return |
| `sampleData` | `boolean` | Yes | `true` for demonstration records |
| `checkoutByUid` | `string` | Yes | Staff UID who checked out the book |
| `returnedByUid` | `string \| null` | No | Staff UID who processed the return |
| `createdAt` | `Timestamp` | Yes | Created timestamp |
| `updatedAt` | `Timestamp` | Yes | Updated timestamp |

---

## 5. `librarySettings/lendingConfig`
Admin-configurable lending defaults.

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `defaultLoanDays` | `integer` | Yes | `1..180` (default `14`) |
| `dailyOverdueRate` | `number` | Yes | `0..100` (default `0.50`) |
| `currencyCode` | `string` | Yes | ISO currency code (default `"USD"`) |
| `updatedAt` | `Timestamp` | Yes | Last updated |
| `updatedByUid` | `string` | Yes | Admin UID |
