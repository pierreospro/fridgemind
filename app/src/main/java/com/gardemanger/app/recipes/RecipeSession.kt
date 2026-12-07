package com.gardemanger.app.recipes

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Recipe generation lives here, on a scope that outlives the Recipes tab.
 * Leaving the screen does not cancel [scope]. Results are written to [store]
 * so the next session shows them until the user generates again.
 *
 * [networkError] is the localized text shown when the request fails before
 * the server answered (connect, DNS, SSL); server-side failures already
 * carry a friendly message from [HttpRecipeApi].
 */
internal class RecipeSession(
    private val store: RecipeStore,
    private val api: RecipeApi,
    private val scope: CoroutineScope,
    private val networkError: String = "Could not connect to the AI service.",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _state = MutableStateFlow(RecipeUiState())
    val state: StateFlow<RecipeUiState> = _state.asStateFlow()
    private var job: Job? = null
    private var generationCompleted = false

    init {
        // Disk reads stay off the main thread. The restore is skipped only once
        // a fresh generation has actually produced results worth showing.
        scope.launch {
            val restored = withContext(ioDispatcher) { store.read() }
            if (!generationCompleted && restored.isNotEmpty()) {
                _state.value = _state.value.copy(
                    recipes = restored,
                    configExpanded = false,
                )
            }
        }
    }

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
                    withContext(ioDispatcher) { store.write(recipes) }
                    generationCompleted = true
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
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.takeIf { it is IllegalStateException }?.message?.takeIf { it.isNotBlank() }
                        ?: networkError,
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
