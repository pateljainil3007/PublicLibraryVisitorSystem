# Security & Authorization Architecture

## Core Principle
UI visibility (hiding admin buttons or showing the Pending Approval screen) is **only for user experience**. Every read, create, update, and delete is authoritatively enforced in `firebase/firestore.rules`.

## 1. Preventing Self-Escalation on Registration
- When a staff member registers on `SignInActivity`, Firebase Auth creates their credentials, and the client writes `staffAccounts/{uid}`.
- `firestore.rules` strictly enforces on `create`:
  - `request.auth.uid == uid`
  - `request.resource.data.role == 'staff'`
  - `request.resource.data.status == 'pending'`
  - `reviewedByUid == null`, `reviewedByEmail == null`, `reviewedAt == null`
- Any attempt from a modified client to register with `role: "admin"` or `status: "approved"` is rejected by Firestore with `PERMISSION_DENIED`.

## 2. One-Time Approval & Instant Revocation
- While `status` is `"pending"`, `"rejected"`, or `"revoked"`, `isApprovedUser()` evaluates to `false`, blocking all reads/writes to `visitors`, `books`, `loans`, and `librarySettings`.
- Once an admin sets `status = "approved"`, the staff member remains approved across logins and devices without needing repeated approval.
- Because `isApprovedUser()` reads `staffAccounts/$(request.auth.uid).data.status == 'approved'` directly inside Firestore rules:
  - Revoking an account (`status = "revoked"`) blocks database access **on the very next Firestore request** without waiting up to 60 minutes for Firebase Auth ID tokens to expire.
  - Both `MainActivity` and `BaseApprovedActivity` also attach real-time listeners to `staffAccounts/{uid}` so active sessions immediately redirect out of library screens when revoked.
- If the optional Cloud Function (`firebase/functions/index.js`) is deployed on Blaze plan, it additionally mirrors `role` and `status` into Firebase Auth custom claims and calls `revokeRefreshTokens(uid)` whenever an account leaves `"approved"` status.

## 3. Administrator Privilege Enforcement
- Only an approved admin (`isApprovedAdmin()`) can:
  - List or view other staff accounts in `staffAccounts`
  - Change another user's `status` (`approved`, `rejected`, `revoked`, `pending`) or `role` (`staff`, `admin`)
  - Update `librarySettings/lendingConfig`
  - Create or delete demonstration records (`sampleData == true`)
- Admins cannot modify their own `role` or `status` through client updates (`request.auth.uid != uid`), preventing accidental self-lockout.
- Regular approved users can only update their own `displayName` and `updatedAt`.

## 4. Transactional Inventory & Loan State Integrity
- Checkout (`isValidRealLoanCreate`) requires an active non-archived visitor, an active non-archived book with `availableCopies > 0`, and verifies via `getAfter()` that `books/{bookId}.availableCopies` decreased by `1` in the same atomic transaction.
- Return (`isValidLoanReturnUpdate`) requires `oldData.status == 'active'`, `newData.status == 'returned'`, immutable checkout/book/visitor snapshots, `returnDate >= checkoutDate`, and verifies via `getAfter()` that `books/{bookId}.availableCopies` increased by `1` without exceeding `totalCopies`.
- Real patron, book, and loan records (`sampleData == false`) cannot be deleted by client apps (`allow delete: if isApprovedAdmin() && resource.data.sampleData == true`). Staff archive visitors and books instead of destroying audit history.
