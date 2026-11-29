/**
 * Trusted server-side script to securely establish the first library administrator
 * without hardcoding admin credentials or secrets in the Android application.
 *
 * Usage:
 *   set GOOGLE_APPLICATION_CREDENTIALS=path/to/service-account.json
 *   node bootstrap-admin.js --email admin@yourlibrary.org --name "Head Librarian"
 *
 * Optional: pass --password "TemporaryStrongPassword!" if the Auth user does not exist yet.
 * If --password is omitted for an existing Auth user, it promotes that existing user to approved admin.
 */

const admin = require("firebase-admin");

function parseArgs(argv) {
  const args = {};
  for (let i = 2; i < argv.length; i++) {
    const key = argv[i];
    if (key.startsWith("--") && i + 1 < argv.length) {
      args[key.slice(2)] = argv[++i];
    }
  }
  return args;
}

async function main() {
  const args = parseArgs(process.argv);
  const email = (args.email || "").trim();
  const displayName = (args.name || "Library Administrator").trim();
  const password = args.password;

  if (!email) {
    console.error("Error: --email is required.");
    console.error("Example: node bootstrap-admin.js --email librarian@example.org --name \"Head Librarian\"");
    process.exit(1);
  }

  if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    console.error("Error: GOOGLE_APPLICATION_CREDENTIALS environment variable must point to a Firebase service account JSON key.");
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
  });

  let userRecord;
  try {
    userRecord = await admin.auth().getUserByEmail(email);
    console.log(`Found existing Firebase Auth user: ${userRecord.uid} (${userRecord.email})`);
    if (displayName && userRecord.displayName !== displayName) {
      userRecord = await admin.auth().updateUser(userRecord.uid, { displayName });
    }
  } catch (err) {
    if (err.code !== "auth/user-not-found") {
      throw err;
    }
    if (!password || password.length < 8) {
      console.error("User does not exist in Firebase Auth yet.");
      console.error("Either sign up/create the user first, or pass --password with at least 8 characters.");
      process.exit(1);
    }
    userRecord = await admin.auth().createUser({
      email,
      password,
      displayName,
      emailVerified: true,
    });
    console.log(`Created new Firebase Auth user: ${userRecord.uid} (${userRecord.email})`);
  }

  // Set trusted Firebase Auth custom claims.
  await admin.auth().setCustomUserClaims(userRecord.uid, {
    role: "admin",
    status: "approved",
    admin: true,
  });

  // Create or update authoritative staffAccounts profile.
  const now = admin.firestore.FieldValue.serverTimestamp();
  const staffRef = admin.firestore().collection("staffAccounts").doc(userRecord.uid);
  const existingSnap = await staffRef.get();

  const payload = {
    uid: userRecord.uid,
    displayName: userRecord.displayName || displayName,
    email: userRecord.email,
    role: "admin",
    status: "approved",
    reviewedByUid: "bootstrap-script",
    reviewedByEmail: "system-bootstrap",
    reviewNote: "Initial administrator provisioned via trusted Admin SDK script.",
    reviewedAt: now,
    updatedAt: now,
  };
  if (!existingSnap.exists) {
    payload.createdAt = now;
  }

  await staffRef.set(payload, { merge: true });
  console.log(`Successfully established approved admin: ${userRecord.email} (uid: ${userRecord.uid})`);
  process.exit(0);
}

main().catch((err) => {
  console.error("Failed to bootstrap admin:", err);
  process.exit(1);
});
