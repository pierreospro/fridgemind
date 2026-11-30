package com.fridgemind.app.recipes

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Recipe generation lives here, on a scope that outlives the Recipes tab.
 * Leaving the screen does not cancel [scope]. Results are written to [store]
 * so the next session shows them until the user generates again.
 */
internal class RecipeSession(
    private val store: RecipeStore,
    private val api: RecipeApi,
    private val scope: CoroutineScope,
) {
    private val restored = store.read()
    private val _state = MutableStateFlow(
        RecipeUiState(
            recipes = restored,
            configExpanded = restored.isEmpty(),
        )
    )
    val state: StateFlow<RecipeUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun update(transform: (RecipeUiState) -> RecipeUiState) {
        _state.value = transform(_state.value)
    }

    fun generate(request: RecipeRequest) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null, configExpanded = false, selectedRecipeIndex = null)
        job = scope.launch {
            try {
                val recipes = api.fetch(request)
                if (recipes.isEmpty()) {
                    _state.value = _state.value.copy(loading = false, error = RECIPE_ERROR_EMPTY)
                } else {
                    store.write(recipes)
                    _state.value = _state.value.copy(
                        loading = false,
                        error = null,
                        recipes = recipes,
                        configExpanded = false,
                        selectedRecipeIndex = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = error.message ?: "Could not connect to the AI service.",
                )
            }
        }
    }
}

internal class FileRecipeStore(private val file: File) : RecipeStore {
    override fun read(): List<GeneratedRecipe> {
        if (!file.isFile) return emptyList()
        val raw = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        return RecipeCodec.decode(raw).orEmpty()
    }

    override fun write(recipes: List<GeneratedRecipe>) {
        file.parentFile?.mkdirs()
        file.writeText(RecipeCodec.encode(recipes))
    }
}
