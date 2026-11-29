# Firebase Setup Guide

Follow these steps to connect **Public Library Manager** (`com.library.publicmanager`) to your own Firebase project.

## 1. Create a Firebase Project
1. Open the [Firebase Console](https://console.firebase.google.com/) and click **Create a project**.
2. Enter a project name (e.g., `public-library-records`) and complete creation.

## 2. Register the Android App and Add `google-services.json`
1. In Firebase Console -> **Project settings** -> **Your apps**, click the **Android** icon.
2. Set **Android package name** to exactly:
   ```
   com.library.publicmanager
   ```
3. Download `google-services.json` and save it at:
   ```
   app/google-services.json
   ```
   > **Important:** `app/google-services.json` is listed in `.gitignore`. Never commit project API keys or service-account JSON files to version control. Use `app/google-services.json.template` only as a structural reference.
4. Rebuild the project in Android Studio (**Sync Project with Gradle Files**). `app/build.gradle` automatically applies `com.google.gms.google-services` when `app/google-services.json` is present.

## 3. Enable Firebase Authentication
1. In Firebase Console -> **Build** -> **Authentication** -> **Get started**.
2. Open the **Sign-in method** tab and enable **Email/Password** (keep Email link disabled unless desired).

## 4. Create Cloud Firestore and Deploy Security Rules
1. In Firebase Console -> **Build** -> **Firestore Database** -> **Create database**.
2. Choose **Start in production mode** and select your closest region.
3. Deploy the security rules and indexes from the `firebase/` directory using the Firebase CLI:
   ```bash
   npm install -g firebase-tools
   firebase login
   cd firebase
   firebase use --add   # select your Firebase project
   firebase deploy --only firestore:rules,firestore:indexes
   ```
   *(Alternatively, copy the contents of `firebase/firestore.rules` into Firebase Console -> **Firestore Database** -> **Rules** and click **Publish**.)*

## 5. Securely Establish the First Administrator
Never hardcode admin passwords or secrets inside the Android app. Choose **one** of these two trusted methods:

### Option A — Trusted Admin SDK Script (Recommended; sets both Custom Claims and Firestore profile)
1. In Firebase Console -> **Project settings** -> **Service accounts**, click **Generate new private key** and save the JSON outside this repository (or as a gitignored path such as `firebase/scripts/service-account.json`).
2. Run:
   ```bash
   cd firebase/scripts
   npm install
   # Windows PowerShell:
   $env:GOOGLE_APPLICATION_CREDENTIALS="C:\path\to\service-account.json"
   node bootstrap-admin.js --email librarian@example.org --name "Head Librarian" --password "ChooseAStrongPassword!"
   ```
   If the user already registered through the app (so their Firebase Auth user exists), omit `--password` and the script will promote them to `role: "admin"`, `status: "approved"`, and set `{ role: "admin", status: "approved", admin: true }` custom claims.

### Option B — Firebase Console Manual Provisioning (Works on Spark Free Plan)
1. Register the first account on the app's Sign-In screen (or create the user in **Authentication** -> **Users**). Note the user's **UID**.
2. Open **Firestore Database** -> `staffAccounts` -> `<UID>` (create the document if not present yet).
3. Set fields:
   - `uid`: `<UID>` (string)
   - `displayName`: `"Head Librarian"` (string)
   - `email`: `"librarian@example.org"` (string)
   - `role`: `"admin"` (string)
   - `status`: `"approved"` (string)
   - `createdAt`, `updatedAt`, `reviewedAt`: current timestamp
4. Restart or refresh the app; the user now has Administrator access.

## 6. (Optional, Blaze Plan) Deploy Cloud Functions for Custom-Claim Sync
Our `firestore.rules` already enforce instant revocation via `staffAccounts/{uid}`, so the app works securely on the **Spark (free)** plan without Cloud Functions. If your project is on the **Blaze** plan and you also want automatic Firebase Auth custom-claim mirroring and server-side refresh-token revocation:
```bash
cd firebase/functions
npm install
cd ..
firebase deploy --only functions
```

## 7. Approving Additional Library Staff
1. New staff register on the Sign-In screen using the **Register Staff** toggle.
2. Their account is saved with `role: "staff"` and `status: "pending"`. They see the **Pending Administrator Approval** screen and cannot read visitors, books, or loans.
3. An approved admin opens **Dashboard -> Staff Approvals & Roles** (or the toolbar shield icon), reviews pending accounts, and clicks **Approve Staff** or **Approve Admin** (or **Reject** / **Revoke Access** later).
4. Approval is one-time: approved staff stay approved across sessions until an admin revokes their access.

## 8. Loading and Removing Demonstration Sample Data
All sample data uses fictional names, `@example.org` / `@example.com` / `@example.net` addresses, `555-01xx` phone numbers, deterministic IDs (`sample_visitor_01`, `sample_book_01`, `sample_loan_01`), and `sampleData: true`.

- **In-app (Admin only):** Open **Dashboard -> Sample Data** and tap **Load Sample Data (Idempotent)** or **Remove Sample Data**.
- **CLI Admin SDK scripts:**
  ```bash
  cd firebase/scripts
  npm install
  # Windows PowerShell:
  $env:GOOGLE_APPLICATION_CREDENTIALS="C:\path\to\service-account.json"
  node seed-sample-data.js
  # To remove sample data later:
  node remove-sample-data.js
  ```
  Both approaches check existing IDs before writing (never duplicating or overwriting existing records) and preserve any sample visitor or book referenced by a non-sample loan during cleanup.
