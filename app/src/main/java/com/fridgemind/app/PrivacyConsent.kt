package com.fridgemind.app

internal const val PREFS_NAME = "fridgemind_prefs"
internal const val KEY_PRIVACY_ACCEPTED = "privacy_notice_accepted"
internal const val KEY_LEGACY_RECIPE_NOTICE = "ai_recipe_notice_accepted"
internal const val PRIVACY_POLICY_URL = "https://pierreospro.github.io/fridgemind/privacy.html"
internal const val FRIDGEMIND_AI_BASE_URL = "https://fridgemind-api.34-155-135-153.sslip.io"

/** First-launch acceptance, or the older in-recipe notice, is enough. */
internal fun isPrivacyAccepted(onboardingAccepted: Boolean, legacyRecipeNoticeAccepted: Boolean): Boolean =
    onboardingAccepted || legacyRecipeNoticeAccepted
