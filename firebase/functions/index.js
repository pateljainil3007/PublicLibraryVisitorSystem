const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");
const admin = require("firebase-admin");

admin.initializeApp();

/**
 * Mirrors users/{uid}.role into Firebase Auth custom claims
 * and revokes refresh tokens immediately when access is revoked or moved back to pending.
 *
 * Note: Firestore Security Rules also check users/{uid}.role directly
 * so revocation is enforced immediately even on Spark plan deployments without Functions.
 */
exports.syncUserRoleClaims = onDocumentWritten("users/{uid}", async (event) => {
  const uid = event.params.uid;
  const afterData = event.data && event.data.after.exists ? event.data.after.data() : null;
  const beforeData = event.data && event.data.before.exists ? event.data.before.data() : null;

  if (!afterData) {
    await admin.auth().setCustomUserClaims(uid, null);
    await admin.auth().revokeRefreshTokens(uid);
    logger.info(`Cleared claims and revoked tokens for deleted user profile ${uid}`);
    return;
  }

  const role = afterData.role || "pending";
  const isAuthorized = role === "admin" || role === "staff";

  await admin.auth().setCustomUserClaims(uid, {
    role,
    admin: role === "admin",
  });

  const beforeRole = beforeData ? beforeData.role : null;
  const wasAuthorized = beforeRole === "admin" || beforeRole === "staff";
  if (wasAuthorized && !isAuthorized) {
    await admin.auth().revokeRefreshTokens(uid);
    logger.info(`Revoked refresh tokens for user ${uid} (new role: ${role})`);
  } else {
    logger.info(`Synced custom claims for ${uid}: role=${role}`);
  }
});
