package com.gardemanger.app

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

/**
 * Interface language. "auto" follows the device locale; the explicit values let
 * someone keep the app in English on a French phone (or the other way round)
 * without changing Android settings.
 */
internal const val LANGUAGE_AUTO = "auto"
internal const val LANGUAGE_ENGLISH = "en"
internal const val LANGUAGE_FRENCH = "fr"

internal const val KEY_LANGUAGE = "app_language"

internal fun resolveFrench(preference: String?, locale: Locale = Locale.getDefault()): Boolean =
    when (preference) {
        LANGUAGE_FRENCH -> true
        LANGUAGE_ENGLISH -> false
        else -> locale.language == "fr"
    }

internal fun storedLanguage(prefs: SharedPreferences): String =
    prefs.getString(KEY_LANGUAGE, LANGUAGE_AUTO) ?: LANGUAGE_AUTO

/** Language used for notifications and anything outside composition. */
internal fun contextIsFrench(context: Context): Boolean =
    resolveFrench(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, LANGUAGE_AUTO),
    )
