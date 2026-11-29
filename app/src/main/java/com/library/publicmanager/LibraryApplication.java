package com.library.publicmanager;

import android.app.Application;

import com.library.publicmanager.data.FirebaseConfigHelper;
import com.library.publicmanager.ui.common.ThemeManager;

/**
 * Application entry point that applies the saved light/dark theme and safely initializes Firebase.
 */
public class LibraryApplication extends Application {

    @Override
    public void onCreate() {
        ThemeManager.applySavedTheme(this);
        super.onCreate();
        FirebaseConfigHelper.ensureInitialized(this);
    }
}
