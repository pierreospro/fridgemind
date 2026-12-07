package com.gardemanger.app

import android.app.Application
import android.util.Log
import com.gardemanger.app.notifications.ExpiryReminders
import io.sentry.android.core.SentryAndroid

/**
 * Starts Sentry only when a DSN was injected at build time.
 * A missing DSN leaves crash reporting off. See the README.
 */
class GardeMangerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Daily expiry reminder. Enqueue is idempotent (unique work, KEEP policy).
        runCatching { ExpiryReminders.schedule(this) }
            .onFailure { Log.w(TAG, "Expiry reminder scheduling failed: ${it.javaClass.simpleName}") }
        val dsn = BuildConfig.SENTRY_DSN.trim()
        if (dsn.isEmpty()) {
            Log.i(TAG, "Crash reporting disabled (SENTRY_DSN is not set).")
            return
        }
        try {
            SentryAndroid.init(this) { options ->
                options.dsn = dsn
                // Leave Sentry data collection unconfigured. The SDK default does not
                // attach personal data. Setting DataCollection options opts into a
                // different default set, so this build does not do that.
                options.tracesSampleRate = null
                options.isEnableAutoSessionTracking = false
                options.isAttachScreenshot = false
            }
        } catch (error: Exception) {
            Log.e(TAG, "Crash reporting could not start: ${error.javaClass.simpleName}")
        }
    }

    private companion object {
        const val TAG = "GardeManger"
    }
}
