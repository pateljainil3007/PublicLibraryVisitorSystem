# Public Library Manager (Android)

A native Java + XML Android application for managing public library visitors, catalog inventory, book lending/returns, operational reports, and staff access approvals backed by Firebase Authentication and Cloud Firestore.

## Technology Stack
- **Language:** 100% Java (`JavaVersion.VERSION_17`), 0% Kotlin
- **UI:** Material 3 XML layouts with ViewBinding (`minSdk 26`, `targetSdk 35`, `compileSdk 35`)
- **Backend:** Firebase Authentication (Email/Password), Cloud Firestore, Firestore Security Rules, and optional Cloud Functions v2 + Admin SDK Node.js scripts

## Project Structure
- `app/` — Android application (`com.library.publicmanager`)
  - `data/model/` — `UserRole`, `StaffAccount` (`users/{uid}`), `Visitor`, `Book`, `Loan`, `LendingConfig`, `DashboardStats`
  - `data/` — `AuthRepository`, `LibraryRepository`, `AdminRepository`, `ErrorMapper`, `FirebaseConfigHelper`
  - `domain/` — `AuthorizationEvaluator`, `InputValidators`, `LoanCalculator`, `InventoryRules`, `SampleDataFactory`
  - `ui/` — Activities, Fragments, and RecyclerView Adapters for Sign-In/Create Account, Authorization Required/Access Revoked (with Copy UID), User Management (search + Change Role picker), Dashboard, Visitors, Books, Loans, and Reports
- `app/src/test/` — JUnit 4 unit tests covering validation, authorization rules, overdue calculations, inventory transitions, and sample data integrity
- `firebase/`
  - `firestore.rules` — Authoritative backend security rules
  - `firestore.indexes.json` — Firestore index definitions
  - `functions/index.js` — Optional Cloud Function syncing `users/{uid}.role` to custom claims & revoking refresh tokens
  - `scripts/` — `bootstrap-admin.js`, `seed-sample-data.js`, `remove-sample-data.js`
- `docs/`
  - [FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md) — Complete Firebase project setup, first-admin provisioning, and sample-data guide
  - [FIRESTORE_DATA_MODEL.md](docs/FIRESTORE_DATA_MODEL.md) — Collection schemas and constraints
  - [SECURITY_MODEL.md](docs/SECURITY_MODEL.md) — Threat model and backend enforcement details

## Building and Running
1. **Add Firebase configuration:** Place your Firebase project's `google-services.json` (for package `com.library.publicmanager`) into `app/google-services.json` (see [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md)).
   - *Note:* If `app/google-services.json` is not yet present, the project still compiles and runs tests locally, and the sign-in screen shows a Firebase setup checklist instead of crashing.
2. **Build the debug APK:**
   - Windows: `.\gradlew.bat assembleDebug`
   - macOS/Linux: `./gradlew assembleDebug`
3. **Run unit tests:**
   - Windows: `.\gradlew.bat testDebugUnitTest`
   - macOS/Linux: `./gradlew testDebugUnitTest`
4. **Open in Android Studio:** Open the project root directory, run **Sync Project with Gradle Files**, and launch on an Android 8.0+ (API 26+) emulator or device.

## First Admin & Sample Data Quick Reference
- **Deploy rules:** `cd firebase && firebase deploy --only firestore:rules,firestore:indexes`
- **Bootstrap first admin:** Run `firebase/scripts/bootstrap-admin.js` with a Firebase service account JSON (or set `role = "admin"` on `users/<UID>` in Firebase Console -> Firestore).
- **Load/remove sample data:** Signed-in admins can use **Dashboard -> Sample Data** in the app, or run `firebase/scripts/seed-sample-data.js` / `remove-sample-data.js`.
