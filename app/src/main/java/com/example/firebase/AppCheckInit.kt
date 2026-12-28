package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_PLACEHOLDER = "recaptcha-site-key-pending-publish"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE,
            )
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!intentToken.isNullOrEmpty()) {
                // Must use commit() synchronously so DebugAppCheckProviderFactory reads the secret.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                return
            }

            val savedToken = prefs.getString(DEBUG_SECRET_KEY, null)
            if (!savedToken.isNullOrEmpty()) {
                Log.d(TAG, "Using previously persisted App Check debug secret.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                return
            }

            // Standalone debug APK (e.g., downloaded from GitHub and launched directly on a phone):
            // prefer the provisioned reCAPTCHA Enterprise site key when available instead of
            // sending an unregistered random debug token.
            if (installRecaptchaProviderIfAvailable(context)) {
                return
            }

            Log.w(TAG, "No debug token or reCAPTCHA site key found; falling back to DebugAppCheckProviderFactory.")
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
        } else {
            installRecaptchaProviderIfAvailable(context)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProviderIfAvailable(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName,
    )
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank() || siteKey == PENDING_PLACEHOLDER) {
        Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
    )
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
