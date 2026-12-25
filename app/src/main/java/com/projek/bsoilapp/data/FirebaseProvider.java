package com.projek.bsoilapp.data;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.FirebaseDatabase;
import com.projek.bsoilapp.BuildConfig;

import java.util.List;

/**
 * Bootstraps Firebase without google-services.json.
 *
 * <p>The app only needs the Realtime Database URL, project id and a public Web API key.
 * No database secret is embedded or required.</p>
 */
public final class FirebaseProvider {

    private FirebaseProvider() {
    }

    public static synchronized FirebaseDatabase database(Context context) {
        FirebaseApp app = getOrCreateApp(context.getApplicationContext());
        return FirebaseDatabase.getInstance(app, BuildConfig.FIREBASE_DATABASE_URL);
    }

    private static FirebaseApp getOrCreateApp(Context context) {
        List<FirebaseApp> apps = FirebaseApp.getApps(context);
        if (!apps.isEmpty()) {
            return apps.get(0);
        }

        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.APPLICATION_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setDatabaseUrl(BuildConfig.FIREBASE_DATABASE_URL)
                .build();

        return FirebaseApp.initializeApp(context, options);
    }
}
