package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext ?: context
    try {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        val firebaseApp = FirebaseApp.getApps(appContext).firstOrNull()
        if (firebaseApp == null) {
            Log.e(
                TAG,
                "FirebaseApp failed to initialize. Ensure app/google-services.json is included in this build."
            )
            return
        }

        installAppCheckProvider(appContext, firebaseApp, intent)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
