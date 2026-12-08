package com.gardemanger.app.recipes

import com.gardemanger.app.data.RecipeFavorite
import com.gardemanger.app.data.RecipeFavoriteDao
import java.util.Locale

internal const val LEGACY_FAVORITES_PREFS = "recipe_favorites"
internal const val KEY_LEGACY_FAVORITES_IMPORTED = "legacy_favorites_imported"

internal fun favoriteKey(title: String): String =
    title.trim().lowercase(Locale.ROOT).ifBlank { "recipe" }

internal fun GeneratedRecipe.toFavorite(savedAt: Long = System.currentTimeMillis()): RecipeFavorite =
    RecipeFavorite(
        recipeKey = favoriteKey(title),
        title = title.trim().ifBlank { "Recipe" },
        payload = RecipeCodec.encode(listOf(this)),
        savedAt = savedAt,
    )

internal fun RecipeFavorite.toRecipe(): GeneratedRecipe? = RecipeCodec.decode(payload)?.firstOrNull()

/** SharedPreferences on main stored a JSON array of recipe objects. */
internal fun legacyFavoritesFromJson(raw: String): List<GeneratedRecipe> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (trimmed.startsWith("{")) {
        RecipeCodec.decode(trimmed)?.let { return it }
        return RecipeCodec.decode("""{"recipes":[$trimmed]}""").orEmpty()
    }
    if (trimmed.startsWith("[")) {
        return RecipeCodec.decode("""{"recipes":$trimmed}""").orEmpty()
    }
    return emptyList()
}

internal suspend fun importLegacyFavorites(raw: String?, dao: RecipeFavoriteDao) {
    if (raw.isNullOrBlank()) return
    legacyFavoritesFromJson(raw).forEach { recipe ->
        val row = recipe.toFavorite()
        if (dao.findByKey(row.recipeKey) == null) dao.upsert(row)
    }
}

internal suspend fun toggleFavorite(dao: RecipeFavoriteDao, recipe: GeneratedRecipe) {
    val key = favoriteKey(recipe.title)
    if (dao.findByKey(key) != null) dao.deleteByKey(key) else dao.upsert(recipe.toFavorite())
}
