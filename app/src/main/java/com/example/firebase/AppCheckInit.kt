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
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val META_PREFS = "sightline_appcheck_meta"
private const val KEY_TRUSTED_INTENT_TOKEN = "trusted_intent_debug_token"
private const val KEY_USER_DEBUG_TOKEN = "user_appcheck_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_PLACEHOLDER = "recaptcha-site-key-pending-publish"

const val FIREBASE_APPCHECK_CONSOLE_URL =
    "https://console.firebase.google.com/project/gen-lang-client-0851550004/appcheck/apps"
const val SIGHTLINE_PACKAGE_NAME = "com.aistudio.sightline.qvkmrx"

object AppCheckStatus {
    @Volatile
    var activeProvider: String = "Not initialized"
        internal set

    @Volatile
    var localDebugToken: String? = null
        internal set
}

fun getUserAppCheckDebugToken(context: Context): String {
    return context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_USER_DEBUG_TOKEN, "")
        .orEmpty()
}

fun saveUserAppCheckDebugToken(context: Context, rawToken: String) {
    val token = rawToken.trim()
    val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
    metaPrefs.edit()
        .putString(KEY_USER_DEBUG_TOKEN, token)
        .commit()

    runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE,
        )
        if (token.isNotEmpty()) {
            debugPrefs.edit().putString(DEBUG_SECRET_KEY, token).commit()
        } else {
            debugPrefs.edit().remove(DEBUG_SECRET_KEY).commit()
        }
        // Clear any cached invalid App Check token so next launch fetches a fresh one.
        context.getSharedPreferences("$TOKEN_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }.onFailure { e ->
        Log.e(TAG, "Failed updating App Check debug token storage", e)
    }
}

fun restartApp(context: Context): Boolean {
    return runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return false
        val component = launchIntent.component ?: return false
        val restartIntent = Intent.makeRestartActivityTask(component)
        context.startActivity(restartIntent)
        Runtime.getRuntime().exit(0)
        true
    }.getOrElse { e ->
        Log.e(TAG, "Failed to restart app cleanly", e)
        false
    }
}

private fun enableAutoRefreshSafely(appCheck: FirebaseAppCheck) {
    runCatching {
        appCheck.setTokenAutoRefreshEnabled(true)
    }.onFailure { e ->
        Log.w(TAG, "Could not enable App Check auto-refresh", e)
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE,
        )
        val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!intentToken.isNullOrEmpty()) {
                // Must use commit() synchronously so DebugAppCheckProviderFactory reads the secret.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(KEY_TRUSTED_INTENT_TOKEN, true)
                    .commit()
                AppCheckStatus.activeProvider = "Debug (Intent)"
                AppCheckStatus.localDebugToken = intentToken
                Log.d(TAG, "App Check debug secret configured from launch Intent.")
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                enableAutoRefreshSafely(appCheck)
                return
            }

            val userToken = metaPrefs.getString(KEY_USER_DEBUG_TOKEN, null)?.trim()
            if (!userToken.isNullOrEmpty()) {
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, userToken)
                    .commit()
                AppCheckStatus.activeProvider = "Debug (User Token)"
                AppCheckStatus.localDebugToken = userToken
                Log.d(TAG, "App Check debug secret configured from user settings.")
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                enableAutoRefreshSafely(appCheck)
                return
            }

            val savedToken = debugPrefs.getString(DEBUG_SECRET_KEY, null)
            val trustedIntent = metaPrefs.getBoolean(KEY_TRUSTED_INTENT_TOKEN, false)
            if (trustedIntent && !savedToken.isNullOrEmpty()) {
                AppCheckStatus.activeProvider = "Debug (Intent cached)"
                AppCheckStatus.localDebugToken = savedToken
                Log.d(TAG, "Using trusted App Check debug secret from previous AI Studio launch.")
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                enableAutoRefreshSafely(appCheck)
                return
            }

            // Clear stale unregistered debug secrets created by older standalone installs.
            if (!savedToken.isNullOrEmpty() && !trustedIntent) {
                debugPrefs.edit().remove(DEBUG_SECRET_KEY).commit()
                context.getSharedPreferences("$TOKEN_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
                Log.d(TAG, "Cleared stale unregistered App Check debug secret and cached token.")
            }

            if (installRecaptchaProviderIfAvailable(context)) {
                return
            }

            AppCheckStatus.activeProvider = "Debug (Unregistered)"
            Log.w(TAG, "No debug token or reCAPTCHA site key found; falling back to DebugAppCheckProviderFactory.")
            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
            enableAutoRefreshSafely(appCheck)
            AppCheckStatus.localDebugToken = debugPrefs.getString(DEBUG_SECRET_KEY, null)
        } else {
            val userToken = metaPrefs.getString(KEY_USER_DEBUG_TOKEN, null)?.trim()
            if (!userToken.isNullOrEmpty()) {
                debugPrefs.edit().putString(DEBUG_SECRET_KEY, userToken).commit()
                AppCheckStatus.activeProvider = "Debug (User Token)"
                AppCheckStatus.localDebugToken = userToken
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                enableAutoRefreshSafely(appCheck)
                return
            }
            installRecaptchaProviderIfAvailable(context)
        }
    } catch (e: Exception) {
        AppCheckStatus.activeProvider = "Init error: ${e.localizedMessage ?: e.javaClass.simpleName}"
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
        AppCheckStatus.activeProvider = "Missing recaptcha_site_key"
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank() || siteKey == PENDING_PLACEHOLDER) {
        AppCheckStatus.activeProvider = "Invalid recaptcha_site_key"
        Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
        return false
    }
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
    )
    enableAutoRefreshSafely(appCheck)
    AppCheckStatus.activeProvider = "reCAPTCHA Enterprise"
    AppCheckStatus.localDebugToken = null
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
