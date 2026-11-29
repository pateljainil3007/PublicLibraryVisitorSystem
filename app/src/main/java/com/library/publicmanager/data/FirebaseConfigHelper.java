package com.library.publicmanager.data;

import android.content.Context;

import com.google.firebase.FirebaseApp;

/**
 * Checks whether {@code app/google-services.json} has been configured for this build.
 */
public final class FirebaseConfigHelper {

    private FirebaseConfigHelper() {
    }

    public static void ensureInitialized(Context context) {
        if (hasGoogleServicesResources(context) && FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context);
        }
    }

    public static boolean isFirebaseConfigured(Context context) {
        if (!hasGoogleServicesResources(context)) {
            return false;
        }
        ensureInitialized(context);
        return !FirebaseApp.getApps(context).isEmpty();
    }

    private static boolean hasGoogleServicesResources(Context context) {
        int appIdRes = context.getResources().getIdentifier(
                "google_app_id",
                "string",
                context.getPackageName());
        if (appIdRes == 0) {
            return false;
        }
        String appId = context.getString(appIdRes);
        return appId != null && !appId.trim().isEmpty() && !appId.contains("YOUR_APP_ID");
    }
}
