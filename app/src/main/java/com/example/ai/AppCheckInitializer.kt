package com.example.ai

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

@Volatile
private var installedMode: String? = null

@Volatile
private var lastConfiguredToken: String? = null

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val appCheck = FirebaseAppCheck.getInstance()
        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val intentDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            if (!intentDebugToken.isNullOrEmpty()) {
                val changed = intentDebugToken != lastConfiguredToken
                if (changed || prefs.getString(DEBUG_SECRET_KEY, null) != intentDebugToken) {
                    // MUST use synchronous commit() so DebugAppCheckProviderFactory reads the secret immediately.
                    val committed = prefs.edit()
                        .putString(DEBUG_SECRET_KEY, intentDebugToken)
                        .commit()
                    lastConfiguredToken = intentDebugToken
                    Log.d(TAG, "App Check debug secret saved from intent (committed=$committed).")
                }
                if (installedMode != "DEBUG") {
                    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                    installedMode = "DEBUG"
                    Log.d(TAG, "DebugAppCheckProviderFactory installed (intent token).")
                }
                return
            }

            val persistedSecret = prefs.getString(DEBUG_SECRET_KEY, null)?.trim()
            if (!persistedSecret.isNullOrEmpty()) {
                lastConfiguredToken = persistedSecret
                if (installedMode != "DEBUG") {
                    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                    installedMode = "DEBUG"
                    Log.d(TAG, "DebugAppCheckProviderFactory installed (persisted secret).")
                }
                return
            }

            // No debug token in intent or SharedPreferences (e.g., debug APK opened directly on a real device).
            // Prefer reCAPTCHA Enterprise when configured so real devices do not generate an unregistered UUID.
            if (installRecaptchaIfConfigured(context, appCheck)) {
                Log.w(TAG, "No debug token supplied; fell back to RecaptchaAppCheckProviderFactory in debug build.")
            } else if (installedMode != "DEBUG") {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                installedMode = "DEBUG"
                Log.w(TAG, "No debug token or reCAPTCHA site key found; installed DebugAppCheckProviderFactory.")
            }
        } else {
            if (!installRecaptchaIfConfigured(context, appCheck)) {
                Log.e(TAG, "Release build missing valid recaptcha_site_key; App Check attestation will fail.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaIfConfigured(context: Context, appCheck: FirebaseAppCheck): Boolean {
    if (installedMode == "RECAPTCHA") return true
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId).trim()
    if (siteKey.isEmpty()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    return try {
        appCheck.installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
        installedMode = "RECAPTCHA"
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to install RecaptchaAppCheckProviderFactory", e)
        false
    }
}
