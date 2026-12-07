package com.gardemanger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.isAvailableToCook
import com.gardemanger.app.localizedName
import com.gardemanger.app.recipes.RECIPE_ERROR_EMPTY
import com.gardemanger.app.recipes.RecipeIngredientInput
import com.gardemanger.app.recipes.RecipeRequest
import com.gardemanger.app.recipes.GeneratedRecipe
import com.gardemanger.app.missingIngredients
import com.gardemanger.app.ui.theme.PaleSage
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.Clay
import com.gardemanger.app.ui.theme.HeartRed
import com.gardemanger.app.recipes.RecipeViewModel
import com.gardemanger.app.recipes.favoriteKey
import com.gardemanger.app.ui.theme.Cream
@Composable
internal fun RecipesScreen(
    foodItems: List<FoodItem>,
    copy: Copy,
    viewModel: RecipeViewModel,
    favoriteKeys: Set<String>,
    onToggleFavorite: (GeneratedRecipe) -> Unit,
    onAddMissing: (GeneratedRecipe) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val french = copy.french
    val available = foodItems.filter { isAvailableToCook(it) }
    val selectedIngredients = if (state.chooseIngredients) available.filter { it.id in state.selectedIngredientIds } else available
    val listState = rememberLazyListState()
    LaunchedEffect(state.loading, state.recipes.size, state.configExpanded) {
        if (!state.loading && state.recipes.isNotEmpty() && !state.configExpanded) {
            listState.animateScrollToItem(0)
        }
    }
    val errorText = when (state.error) {
        null -> null
        RECIPE_ERROR_EMPTY -> copy.noRecipes
        else -> state.error
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(copy.cookTitle, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(copy.cookSubtitle, color = MutedGreen, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
        }
        if (state.loading) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = SageGreen)
                        Text(copy.generating, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(copy.generatingBody, color = MutedGreen, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            }
        }
        if (state.configExpanded) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(copy.selectedCount(if (state.chooseIngredients) selectedIngredients.size else available.size, available.size), color = SageGreen, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = viewModel::useAllIngredients) {
                                Text(copy.useAll, color = if (!state.chooseIngredients) SageGreen else MutedGreen, fontWeight = if (!state.chooseIngredients) FontWeight.Bold else FontWeight.Normal)
                            }
                            TextButton(onClick = { viewModel.beginChoosing(available.map { it.id }.toSet()) }) {
                                Text(copy.chooseIngredients, color = if (state.chooseIngredients) SageGreen else MutedGreen, fontWeight = if (state.chooseIngredients) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                        if (state.chooseIngredients) {
                            Row {
                                TextButton(onClick = { viewModel.selectAll(available.map { it.id }.toSet()) }) { Text(copy.selectAll, color = SageGreen) }
                                TextButton(onClick = viewModel::clearSelection) { Text(copy.clear, color = MutedGreen) }
                            }
                            available.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleIngredient(item.id) },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = item.id in state.selectedIngredientIds, onCheckedChange = { viewModel.toggleIngredient(item.id) })
                                    Column {
                                        Text(item.localizedName(french), color = Ink, fontWeight = FontWeight.Medium)
                                        Text("${item.quantity} ${item.unit}", color = MutedGreen, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            Text(
                                available.take(12).joinToString { "${it.localizedName(french)} (${it.quantity} ${it.unit})" }.ifBlank { copy.needFood },
                                color = MutedGreen,
                                fontSize = 12.sp,
                            )
                        }
                        OutlinedTextField(
                            value = state.dietary,
                            onValueChange = viewModel::updateDietary,
                            label = { Text(copy.preferences) },
                            placeholder = { Text(copy.preferencesHint) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(copy.servings, color = Ink)
                            TextButton(onClick = { viewModel.updateServings(state.servings - 1) }) { Text("−") }
                            Text("${state.servings}", color = Ink, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { viewModel.updateServings(state.servings + 1) }) { Text("+") }
                        }
                        Button(
                            onClick = {
                                viewModel.generate(
                                    RecipeRequest(
                                        ingredients = selectedIngredients.map {
                                            RecipeIngredientInput(it.localizedName(french), it.quantity, it.unit, it.expiryDate)
                                        },
                                        servings = state.servings,
                                        dietary = state.dietary,
                                        language = if (french) "French" else "Auto",
                                    )
                                )
                            },
                            enabled = !state.loading && selectedIngredients.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.loading) copy.generating else copy.generate) }
                        if (available.isEmpty()) Text(copy.needFood, color = MutedGreen, fontSize = 12.sp)
                        else if (state.chooseIngredients && selectedIngredients.isEmpty()) Text(copy.needChoice, color = MutedGreen, fontSize = 12.sp)
                    }
                }
            }
        } else {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(copy.recipeCount(state.recipes.size), color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.setConfigExpanded(true) }) { Text(copy.editSetup, color = SageGreen) }
                    }
                }
            }
        }
        if (errorText != null) item { Text(errorText, color = Clay, fontSize = 13.sp) }
        itemsIndexed(state.recipes, key = { index, recipe -> "$index-${recipe.title}" }) { index, recipe ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftCream),
                modifier = Modifier.fillMaxWidth().clickable { viewModel.selectRecipe(index) },
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val saved = favoriteKey(recipe.title) in favoriteKeys
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            recipe.title.ifBlank { copy.recipes },
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onToggleFavorite(recipe) }) {
                            Icon(
                                if (saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (saved) copy.removeFavorite else copy.saveFavorite,
                                tint = if (saved) HeartRed else SageGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    if (recipe.description.isNotBlank()) Text(recipe.description, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                    Text("${recipe.prepMinutes} min · ${recipe.cookMinutes} min · ${recipe.servings}", color = SageGreen, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("${recipe.ingredients.size} · ${recipe.steps.size}", color = MutedGreen, fontSize = 14.sp)
                    if (recipe.usesExpiringSoon) Text(copy.usesSoon, color = SageGreen, fontSize = 13.sp)
                    Text(copy.viewFull, color = SageGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }

    val selected = state.selectedRecipeIndex?.let { state.recipes.getOrNull(it) }
    if (selected != null) {
        RecipeDetailDialog(selected, copy, onDismiss = { viewModel.selectRecipe(null) }, onAddMissing = onAddMissing)
    }
}

@Composable
internal fun RecipeDetailDialog(recipe: GeneratedRecipe, copy: Copy, onAddMissing: ((GeneratedRecipe) -> Unit)? = null, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(recipe.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("${recipe.prepMinutes} min · ${recipe.cookMinutes} min · ${recipe.servings}", color = SageGreen, fontSize = 12.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (recipe.description.isNotBlank()) Text(recipe.description, color = MutedGreen, fontSize = 14.sp, lineHeight = 20.sp)
                Text(copy.ingredients, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                recipe.ingredients.forEach { ingredient ->
                    Text(
                        "${ingredient.quantity} ${ingredient.unit} ${ingredient.name}" + if (ingredient.fromInventory) "" else " ${copy.notInInventory}",
                        color = Ink,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
                Text(copy.method, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                recipe.steps.forEachIndexed { index, step ->
                    Text("${index + 1}. $step", color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                }
                val missing = missingIngredients(recipe)
                if (missing.isNotEmpty()) {
                    TextButton(
                        onClick = { onAddMissing?.invoke(recipe); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(containerColor = PaleSage),
                    ) {
                        Text(copy.addMissingToShopping(missing.size), color = SageGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(copy.close, color = SageGreen) } },
        containerColor = Cream,
    )
}


