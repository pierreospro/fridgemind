package com.gardemanger.app

import com.gardemanger.app.recipes.GeneratedRecipe
import com.gardemanger.app.recipes.RECIPE_ERROR_EMPTY
import com.gardemanger.app.recipes.RecipeApi
import com.gardemanger.app.recipes.RecipeCodec
import com.gardemanger.app.recipes.RecipeIngredient
import com.gardemanger.app.recipes.RecipeIngredientInput
import com.gardemanger.app.recipes.RecipeRequest
import com.gardemanger.app.recipes.RecipeSession
import com.gardemanger.app.recipes.RecipeStore
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RecipeSessionTest {
    @Test
    fun generationContinuesAfterTheUiScopeIsCancelledAndResultsAreRestored() = runTest {
        val gate = CompletableDeferred<List<GeneratedRecipe>>()
        val ui = CoroutineScope(SupervisorJob())
        val store = MemoryRecipeStore()
        val session = RecipeSession(store, RecipeApi { gate.await() }, this, ioDispatcher = StandardTestDispatcher(testScheduler))
        session.generate(request())
        assertTrue(session.state.value.loading)
        ui.cancel()
        assertTrue("leaving the screen must not drop the in-flight request", session.state.value.loading)
        gate.complete(listOf(recipe("Soupe de poireau")))
        advanceUntilIdle()
        assertFalse(session.state.value.loading)
        assertEquals("Soupe de poireau", session.state.value.recipes.single().title)
        assertFalse(session.state.value.configExpanded)

        val restored = RecipeSession(store, RecipeApi { emptyList() }, this, ioDispatcher = StandardTestDispatcher(testScheduler))
        advanceUntilIdle()
        assertEquals("Soupe de poireau", restored.state.value.recipes.single().title)
        assertFalse(restored.state.value.configExpanded)
        assertFalse(restored.state.value.loading)
    }

    @Test
    fun aFailedGenerationKeepsThePreviousRecipes() = runTest {
        val store = MemoryRecipeStore().apply { write(listOf(recipe("Old"))) }
        val session = RecipeSession(store, RecipeApi { throw IllegalStateException("Recipe service unavailable.") }, this, ioDispatcher = StandardTestDispatcher(testScheduler))
        advanceUntilIdle()
        assertEquals("Old", session.state.value.recipes.single().title)
        session.generate(request())
        advanceUntilIdle()
        assertEquals("Old", session.state.value.recipes.single().title)
        assertEquals("Recipe service unavailable.", session.state.value.error)
        assertFalse(session.state.value.loading)
    }

    @Test
    fun anEmptyResponseDoesNotWipeStoredRecipes() = runTest {
        val store = MemoryRecipeStore().apply { write(listOf(recipe("Old"))) }
        val session = RecipeSession(store, RecipeApi { emptyList() }, this, ioDispatcher = StandardTestDispatcher(testScheduler))
        session.generate(request())
        advanceUntilIdle()
        assertEquals(RECIPE_ERROR_EMPTY, session.state.value.error)
        assertEquals("Old", session.state.value.recipes.single().title)
    }

    @Test
    fun codecRoundTripsRecipesAndTheFileStore() {
        val original = listOf(
            recipe("Soupe \"maison\"").copy(
                description = "Crème fraîche\nline",
                ingredients = listOf(RecipeIngredient("Poireau", "1", "piece", true)),
                steps = listOf("Couper", "Cuire l'oignon"),
            )
        )
        val decoded = RecipeCodec.decode(RecipeCodec.encode(original))
        assertEquals(original, decoded)
        assertNull(RecipeCodec.decode("{"))

        val file = File.createTempFile("recipes", ".json")
        val store = com.gardemanger.app.recipes.FileRecipeStore(file)
        store.write(original)
        assertEquals(original, store.read())
        file.delete()
    }

    private fun request() = RecipeRequest(
        ingredients = listOf(RecipeIngredientInput("Leek", "1", "piece", null)),
        servings = 2,
        dietary = "",
        language = "French",
    )

    private fun recipe(title: String) = GeneratedRecipe(
        title = title,
        description = "Bowl",
        prepMinutes = 10,
        cookMinutes = 20,
        servings = 2,
        ingredients = emptyList(),
        steps = listOf("Cook"),
        usesExpiringSoon = true,
    )
}

private class MemoryRecipeStore : RecipeStore {
    private var recipes: List<GeneratedRecipe> = emptyList()
    override fun read(): List<GeneratedRecipe> = recipes
    override fun write(recipes: List<GeneratedRecipe>) {
        this.recipes = recipes
    }
}
