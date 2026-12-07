package com.gardemanger.app.recipes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gardemanger.app.ui.usesFrench
import java.io.File
import java.util.Locale

internal class RecipeViewModel(app: Application) : AndroidViewModel(app) {
    private val session = RecipeSession(
        store = FileRecipeStore(File(app.filesDir, "recipe_results.json")),
        api = HttpRecipeApi(),
        scope = viewModelScope,
        networkError = if (usesFrench(Locale.getDefault())) {
            "Impossible de joindre le service d'IA. Vérifiez votre connexion et réessayez."
        } else {
            "Could not reach the AI service. Check your connection and try again."
        },
    )

    val state = session.state

    fun updateDietary(value: String) = session.update { it.copy(dietary = value) }

    fun updateServings(value: Int) = session.update { it.copy(servings = value.coerceIn(1, 12)) }

    fun useAllIngredients() = session.update { it.copy(chooseIngredients = false) }

    fun beginChoosing(availableIds: Set<Long>) = session.update {
        it.copy(chooseIngredients = true, selectedIngredientIds = availableIds)
    }

    fun toggleIngredient(id: Long) = session.update {
        val next = if (id in it.selectedIngredientIds) it.selectedIngredientIds - id else it.selectedIngredientIds + id
        it.copy(selectedIngredientIds = next)
    }

    fun selectAll(ids: Set<Long>) = session.update { it.copy(selectedIngredientIds = ids) }

    fun clearSelection() = session.update { it.copy(selectedIngredientIds = emptySet()) }

    fun setConfigExpanded(expanded: Boolean) = session.update { it.copy(configExpanded = expanded) }

    fun selectRecipe(index: Int?) = session.update { it.copy(selectedRecipeIndex = index) }

    fun generate(request: RecipeRequest) = session.generate(request)
}
