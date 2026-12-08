package com.gardemanger.app

internal fun appTokenHeader(configuredToken: String): Pair<String, String>? =
    optionalSecretHeader("X-FridgeMind-Token", configuredToken)

internal fun testerTokenHeader(configuredToken: String): Pair<String, String>? =
    optionalSecretHeader("X-FridgeMind-Tester-Token", configuredToken)

private fun optionalSecretHeader(name: String, configuredToken: String): Pair<String, String>? {
    val token = configuredToken.trim()
    if (token.isEmpty()) return null
    return name to token
}

internal fun friendlyApiMessage(
    statusCode: Int,
    serverError: String?,
    bodyLooksLikeHtml: Boolean,
    fallback: String,
    tooLarge: String = "That request is too large. Try fewer ingredients.",
): String {
    when (statusCode) {
        401, 403 -> return "Garde-Manger couldn't verify this request. Please update the app and try again."
        413 -> return tooLarge
        429 -> return "You've made several requests recently. Please wait a little while and try again."
    }
    val clean = serverError?.trim().orEmpty()
    if (!bodyLooksLikeHtml && clean.isNotBlank()) return clean
    return fallback
}

internal fun friendlyApiError(
    statusCode: Int,
    responseText: String,
    fallback: String,
    tooLarge: String = "That request is too large. Try fewer ingredients.",
): String {
    val serverError = try {
        org.json.JSONObject(responseText).optString("error").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        if (responseText.trimStart().startsWith("<")) null
        else responseText.trim().take(240).ifBlank { null }
    }
    return friendlyApiMessage(
        statusCode = statusCode,
        serverError = serverError,
        bodyLooksLikeHtml = responseText.trimStart().startsWith("<"),
        fallback = fallback,
        tooLarge = tooLarge,
    )
}
