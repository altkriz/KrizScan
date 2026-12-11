package com.kriztech.scan.util

import android.content.Context
import android.os.Build
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.kriztech.scan.BuildConfig

/**
 * Lightweight Firebase SDK bridge bound to app/google-services.json (krizscan-88fe8).
 * Enables Firebase Analytics and Firebase Crashlytics for crash diagnostics across
 * Android devices and cameras while keeping all scanned documents, OCR text, and
 * signatures 100% local on-device.
 */
object FirebaseBridge {
    @Volatile
    private var analytics: FirebaseAnalytics? = null

    @Volatile
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            val fa = FirebaseAnalytics.getInstance(appCtx)
            analytics = fa
            fa.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)

            val cr = FirebaseCrashlytics.getInstance()
            cr.setCrashlyticsCollectionEnabled(true)
            cr.setCustomKey("app_version", BuildConfig.VERSION_NAME)
            cr.setCustomKey("android_sdk", Build.VERSION.SDK_INT)
            cr.setCustomKey("device_manufacturer", Build.MANUFACTURER)
            cr.setCustomKey("device_model", Build.MODEL)
            crashlytics = cr
        }
    }

    fun logScreen(screenName: String) {
        runCatching {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
            }
            analytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
            crashlytics?.log("screen:$screenName")
            crashlytics?.setCustomKey("last_screen", screenName)
        }
    }

    fun logEvent(name: String, params: Map<String, String> = emptyMap()) {
        runCatching {
            val bundle = if (params.isEmpty()) null else Bundle().apply {
                params.forEach { (k, v) -> putString(k, v) }
            }
            analytics?.logEvent(name, bundle)
            crashlytics?.log("event:$name")
        }
    }

    fun recordNonFatal(tag: String, error: Throwable) {
        runCatching {
            crashlytics?.log("non_fatal:$tag:${error.javaClass.simpleName}")
            crashlytics?.recordException(error)
        }
    }
}
