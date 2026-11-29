const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");
const admin = require("firebase-admin");

admin.initializeApp();

/**
 * Mirrors staffAccounts/{uid} role and status into Firebase Auth custom claims
 * and revokes refresh tokens immediately when access is revoked or rejected.
 *
 * Note: Firestore Security Rules also check staffAccounts/{uid}.status directly
 * so revocation is enforced immediately even on Spark plan deployments without Functions.
 */
exports.syncStaffAccountClaims = onDocumentWritten("staffAccounts/{uid}", async (event) => {
  const uid = event.params.uid;
  const afterData = event.data && event.data.after.exists ? event.data.after.data() : null;
  const beforeData = event.data && event.data.before.exists ? event.data.before.data() : null;

  if (!afterData) {
    await admin.auth().setCustomUserClaims(uid, null);
    await admin.auth().revokeRefreshTokens(uid);
    logger.info(`Cleared claims and revoked tokens for deleted staff profile ${uid}`);
    return;
  }

  const role = afterData.role === "admin" ? "admin" : "staff";
  const status = afterData.status || "pending";
  const isApproved = status === "approved";

  await admin.auth().setCustomUserClaims(uid, {
    role,
    status,
    admin: isApproved && role === "admin",
  });

  const previouslyApproved = beforeData && beforeData.status === "approved";
  if (previouslyApproved && !isApproved) {
    await admin.auth().revokeRefreshTokens(uid);
    logger.info(`Revoked refresh tokens for staff ${uid} (new status: ${status})`);
  } else {
    logger.info(`Synced custom claims for ${uid}: role=${role}, status=${status}`);
  }
});
