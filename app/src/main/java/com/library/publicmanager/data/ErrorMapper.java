package com.library.publicmanager.data;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Translates Firebase Authentication and Cloud Firestore exceptions into clear user-facing messages.
 */
public final class ErrorMapper {

    private ErrorMapper() {
    }

    public static String map(Throwable error, String fallbackMessage) {
        if (error == null) {
            return fallbackMessage;
        }
        if (error instanceof FirebaseNetworkException) {
            return "Network connection unavailable. Check your internet connection and try again.";
        }
        if (error instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) error).getErrorCode();
            switch (code) {
                case "ERROR_INVALID_EMAIL":
                    return "The email address format is invalid.";
                case "ERROR_USER_NOT_FOUND":
                case "ERROR_WRONG_PASSWORD":
                case "ERROR_INVALID_CREDENTIAL":
                    return "Invalid email or password. Please verify your credentials and try again.";
                case "ERROR_USER_DISABLED":
                    return "This account has been disabled in Firebase Authentication.";
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    return "An account with this email address already exists. Sign in instead.";
                case "ERROR_WEAK_PASSWORD":
                    return "Password is too weak. Use at least 8 characters with letters and numbers.";
                case "ERROR_TOO_MANY_REQUESTS":
                    return "Too many attempts. Please wait a moment before trying again.";
                default:
                    return safeMessage(error.getMessage(), fallbackMessage);
            }
        }
        if (error instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) error).getCode();
            switch (code) {
                case PERMISSION_DENIED:
                    return "Permission denied by Firestore Security Rules. Verify that your staff account is approved and has the required role.";
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED:
                    return "Unable to reach Cloud Firestore. Check your network connection and retry.";
                case NOT_FOUND:
                    return "The requested record no longer exists.";
                case ALREADY_EXISTS:
                    return "A matching record already exists.";
                case ABORTED:
                    return "Record changed concurrently by another staff member. Please refresh and try again.";
                case FAILED_PRECONDITION:
                    return safeMessage(error.getMessage(), "Operation blocked because database preconditions were not met.");
                default:
                    return safeMessage(error.getMessage(), fallbackMessage);
            }
        }
        if (error instanceof IllegalStateException || error instanceof IllegalArgumentException) {
            return safeMessage(error.getMessage(), fallbackMessage);
        }
        return safeMessage(error.getMessage(), fallbackMessage);
    }

    private static String safeMessage(String message, String fallback) {
        return (message == null || message.trim().isEmpty()) ? fallback : message.trim();
    }
}
