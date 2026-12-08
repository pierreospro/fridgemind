package com.gardemanger.app

internal const val PREFS_NAME = "fridgemind_prefs"
internal const val KEY_PRIVACY_ACCEPTED = "privacy_notice_accepted"
internal const val KEY_LEGACY_RECIPE_NOTICE = "ai_recipe_notice_accepted"
internal const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"
internal const val PRIVACY_POLICY_URL = "https://pierreospro.github.io/fridgemind/privacy.html"

/**
 * API host for recipes and scanning. Overridable at build time with the
 * FRIDGEMIND_AI_BASE_URL Gradle property, local.properties entry, or
 * environment variable, so moving the backend needs no source change.
 */
internal val FRIDGEMIND_AI_BASE_URL: String
    get() = BuildConfig.FRIDGEMIND_AI_BASE_URL.trimEnd('/')

/** First-launch acceptance, or the older in-recipe notice, is enough. */
internal fun isPrivacyAccepted(onboardingAccepted: Boolean, legacyRecipeNoticeAccepted: Boolean): Boolean =
    onboardingAccepted || legacyRecipeNoticeAccepted
