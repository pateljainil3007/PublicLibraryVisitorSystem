# Security & Authorization Architecture

## Core Principle
UI visibility (hiding admin buttons or showing the Authorization Required screen) is **only for user experience**. Every read, create, update, and delete is authoritatively enforced in `firebase/firestore.rules`.

## 1. Preventing Self-Escalation on Registration
- When a staff member creates an account on `SignInActivity`, Firebase Auth creates their credentials, and the client writes `users/{uid}` via `ensurePendingProfile`.
- `firestore.rules` strictly enforces on `create`:
  - `request.auth.uid == uid`
  - `request.resource.data.role == 'pending'`
  - Keys strictly limited to `['uid', 'email', 'displayName', 'role', 'createdAt', 'updatedAt']`
- Any attempt from a modified client to register with `role: "admin"` or `role: "staff"` is rejected by Firestore with `PERMISSION_DENIED`.

## 2. One-Time Approval & Instant Revocation
- While `role` is `"pending"` or `"revoked"`, `isApprovedUser()` evaluates to `false`, blocking all reads/writes to `visitors`, `books`, `loans`, and `librarySettings`.
- Once an admin updates `users/{uid}.role` to `"staff"` or `"admin"`, the user remains authorized across logins and devices without needing repeated approval.
- Because `isApprovedUser()` reads `users/$(request.auth.uid).data.role in ['staff', 'admin']` directly inside Firestore rules:
  - Revoking an account (`role = "revoked"` or `"pending"`) blocks database access **on the very next Firestore request** without waiting up to 60 minutes for Firebase Auth ID tokens to expire.
  - Both `MainActivity` and `BaseApprovedActivity` also attach real-time listeners to `users/{uid}` so active sessions immediately redirect out of library screens when revoked.
- If the optional Cloud Function (`firebase/functions/index.js`) is deployed on Blaze plan, it additionally mirrors `role` into Firebase Auth custom claims and calls `revokeRefreshTokens(uid)` whenever an account leaves `"staff"`/`"admin"` role.

## 3. Administrator Privilege Enforcement
- Only an active admin (`isApprovedAdmin()`, requiring `users/$(request.auth.uid).data.role == 'admin'`) can:
  - List or view other user profiles in `users`
  - Update another user's `role` (`admin`, `staff`, `pending`, or `revoked`)
  - Update `librarySettings/lendingConfig`
  - Create or delete demonstration records (`sampleData == true`)
- Admins cannot modify their own `role` through client updates (`request.auth.uid != uid`), preventing accidental self-lockout.
- Regular authorized users can only update their own `displayName` and `updatedAt`.

## 4. Transactional Inventory & Loan State Integrity
- Checkout (`isValidRealLoanCreate`) requires an active non-archived visitor, an active non-archived book with `availableCopies > 0`, and verifies via `getAfter()` that `books/{bookId}.availableCopies` decreased by `1` in the same atomic transaction.
- Return (`isValidLoanReturnUpdate`) requires `oldData.status == 'active'`, `newData.status == 'returned'`, immutable checkout/book/visitor snapshots, `returnDate >= checkoutDate`, and verifies via `getAfter()` that `books/{bookId}.availableCopies` increased by `1` without exceeding `totalCopies`.
- Real patron, book, and loan records (`sampleData == false`) cannot be deleted by client apps (`allow delete: if isApprovedAdmin() && resource.data.sampleData == true`). Staff archive visitors and books instead of destroying audit history.
