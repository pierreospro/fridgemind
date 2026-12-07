package com.gardemanger.app.recipes

internal data class GeneratedRecipe(
    val title: String,
    val description: String,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val servings: Int,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val usesExpiringSoon: Boolean,
)

internal data class RecipeIngredient(
    val name: String,
    val quantity: String,
    val unit: String,
    val fromInventory: Boolean,
)

internal data class RecipeIngredientInput(
    val name: String,
    val quantity: String,
    val unit: String,
    val expiryDate: String?,
)

internal data class RecipeRequest(
    val ingredients: List<RecipeIngredientInput>,
    val servings: Int,
    val dietary: String,
    val language: String,
)

internal data class RecipeUiState(
    val dietary: String = "",
    val servings: Int = 2,
    val chooseIngredients: Boolean = false,
    val selectedIngredientIds: Set<Long> = emptySet(),
    val loading: Boolean = false,
    val error: String? = null,
    val recipes: List<GeneratedRecipe> = emptyList(),
    val selectedRecipeIndex: Int? = null,
    val configExpanded: Boolean = true,
)

internal const val RECIPE_ERROR_EMPTY = "fridgemind:no-recipes"

internal fun interface RecipeApi {
    suspend fun fetch(request: RecipeRequest): List<GeneratedRecipe>
}

internal interface RecipeStore {
    fun read(): List<GeneratedRecipe>
    fun write(recipes: List<GeneratedRecipe>)
}
