package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Safely checks whether Firebase has been initialized (e.g. when google-services.json is absent)
 * so the app runs offline/locally without crashing on launch or sign-in taps.
 */
object FirebaseGuard {
    fun isInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (e: Exception) {
            Log.w("FirebaseGuard", "Firebase not initialized: ${e.message}")
            false
        }
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        if (!isInitialized(context)) return null
        return try {
            Firebase.auth
        } catch (e: Exception) {
            Log.w("FirebaseGuard", "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }

    fun firestoreOrNull(context: Context): FirebaseFirestore? {
        if (!isInitialized(context)) return null
        return try {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        } catch (e: Exception) {
            Log.w("FirebaseGuard", "Firestore unavailable: ${e.message}")
            null
        }
    }
}
