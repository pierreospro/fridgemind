package com.gardemanger.app.recipes

import com.gardemanger.app.BuildConfig
import com.gardemanger.app.FRIDGEMIND_AI_BASE_URL
import com.gardemanger.app.appTokenHeader
import com.gardemanger.app.testerTokenHeader
import com.gardemanger.app.friendlyApiError
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal class HttpRecipeApi : RecipeApi {
    override suspend fun fetch(request: RecipeRequest): List<GeneratedRecipe> = withContext(Dispatchers.IO) {
        val connection = (URL("$FRIDGEMIND_AI_BASE_URL/api/recipes").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 120_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            appTokenHeader(BuildConfig.FRIDGEMIND_APP_TOKEN)?.let { (name, value) ->
                connection.setRequestProperty(name, value)
            }
            testerTokenHeader(BuildConfig.FRIDGEMIND_TESTER_TOKEN)?.let { (name, value) ->
                connection.setRequestProperty(name, value)
            }
            val inventory = JSONArray()
            request.ingredients.forEach { item ->
                inventory.put(
                    JSONObject()
                        .put("name", item.name)
                        .put("quantity", item.quantity)
                        .put("unit", item.unit)
                        .put("expiryDate", item.expiryDate ?: JSONObject.NULL)
                )
            }
            val body = JSONObject()
                .put("ingredients", inventory)
                .put("servings", request.servings)
                .put("dietaryPreferences", request.dietary)
                .put("language", request.language)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (responseCode !in 200..299) {
                throw IllegalStateException(friendlyApiError(responseCode, responseText, "Recipe service unavailable."))
            }
            val array = JSONObject(responseText).optJSONArray("recipes") ?: JSONArray()
            (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.toRecipe(request.servings) }
        } finally {
            connection.disconnect()
        }
    }
}

private fun JSONObject.toRecipe(fallbackServings: Int): GeneratedRecipe {
    val ingredients = optJSONArray("ingredients") ?: JSONArray()
    val steps = optJSONArray("steps") ?: JSONArray()
    return GeneratedRecipe(
        title = optString("title", "Recipe"),
        description = optString("description"),
        prepMinutes = optInt("prepMinutes"),
        cookMinutes = optInt("cookMinutes"),
        servings = optInt("servings", fallbackServings),
        usesExpiringSoon = optBoolean("usesExpiringSoon"),
        ingredients = (0 until ingredients.length()).mapNotNull { index ->
            val item = ingredients.optJSONObject(index) ?: return@mapNotNull null
            RecipeIngredient(
                name = item.optString("name"),
                quantity = item.optString("quantity"),
                unit = item.optString("unit"),
                fromInventory = item.optBoolean("fromInventory"),
            )
        },
        steps = (0 until steps.length()).map { steps.optString(it) }.filter { it.isNotBlank() },
    )
}
