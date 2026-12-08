package com.gardemanger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.HeartRed
import androidx.compose.ui.unit.sp
import com.gardemanger.app.recipes.GeneratedRecipe

@Composable
internal fun FavoritesScreen(
    favorites: List<GeneratedRecipe>,
    copy: Copy,
    onRemove: (GeneratedRecipe) -> Unit,
    onAddMissing: ((GeneratedRecipe) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf<GeneratedRecipe?>(null) }
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text(copy.favoritesTitle, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
        Text(copy.favoritesSubtitle, color = MutedGreen, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        if (favorites.isEmpty()) {
            EmptyState("♡", copy.favoritesEmptyTitle, copy.favoritesEmptyBody, Modifier.fillMaxWidth())
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(favorites, key = { "${it.title}-${it.steps.size}" }) { recipe ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = SoftCream),
                        modifier = Modifier.fillMaxWidth().clickable { open = recipe },
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(recipe.title.ifBlank { copy.recipes }, color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            if (recipe.description.isNotBlank()) {
                                Text(recipe.description, color = MutedGreen, fontSize = 13.sp, maxLines = 3)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(copy.savedFavorite, color = SageGreen, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemove(recipe) }) {
                                    Icon(Icons.Default.Favorite, contentDescription = copy.removeFavorite, tint = HeartRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    open?.let { recipe ->
        RecipeDetailDialog(recipe, copy, onDismiss = { open = null })
    }
}
