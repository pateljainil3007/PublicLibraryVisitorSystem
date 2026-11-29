package com.library.publicmanager;

import android.app.Application;

import com.library.publicmanager.data.FirebaseConfigHelper;

/**
 * Application entry point that safely initializes Firebase when configured.
 */
public class LibraryApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseConfigHelper.ensureInitialized(this);
    }
}
