package com.gardemanger.app.ui

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardemanger.app.LANGUAGE_AUTO
import com.gardemanger.app.KEY_LEGACY_RECIPE_NOTICE
import com.gardemanger.app.KEY_LANGUAGE
import com.gardemanger.app.KEY_NOTIFICATIONS_ASKED
import com.gardemanger.app.KEY_PRIVACY_ACCEPTED
import com.gardemanger.app.PREFS_NAME
import com.gardemanger.app.notifications.ExpiryReminders
import com.gardemanger.app.recipes.KEY_LEGACY_FAVORITES_IMPORTED
import com.gardemanger.app.recipes.LEGACY_FAVORITES_PREFS
import com.gardemanger.app.recipes.favoriteKey
import com.gardemanger.app.recipes.importLegacyFavorites
import com.gardemanger.app.recipes.toRecipe
import com.gardemanger.app.recipes.toggleFavorite
import com.gardemanger.app.resolveFrench
import com.gardemanger.app.storedLanguage
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.data.FridgeDatabase
import com.gardemanger.app.data.ShoppingItem
import com.gardemanger.app.isAlreadyOnShoppingList
import com.gardemanger.app.missingIngredients
import com.gardemanger.app.planScanMerge
import com.gardemanger.app.planShoppingAdds
import androidx.room.withTransaction
import com.gardemanger.app.isOutOfStock
import com.gardemanger.app.isPrivacyAccepted
import com.gardemanger.app.ui.theme.Cream
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.localizedName
import com.gardemanger.app.recipes.RecipeViewModel
import kotlinx.coroutines.launch

@Composable
internal fun GardeMangerRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    // Language lives in state so a change in Settings re-renders every screen at once.
    var language by remember { mutableStateOf(storedLanguage(prefs)) }
    val french = resolveFrench(language)
    val copy = remember(french) { Copy(french) }
    var accepted by remember {
        mutableStateOf(isPrivacyAccepted(prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false), prefs.getBoolean(KEY_LEGACY_RECIPE_NOTICE, false)))
    }
    if (!accepted) {
        Surface(color = Cream) {
            OnboardingScreen(copy) {
                prefs.edit().putBoolean(KEY_PRIVACY_ACCEPTED, true).apply()
                accepted = true
            }
        }
    } else {
        GardeMangerApp(
            copy = copy,
            language = language,
            onLanguageChange = { chosen ->
                prefs.edit().putString(KEY_LANGUAGE, chosen).apply()
                language = chosen
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GardeMangerApp(
    copy: Copy,
    language: String,
    onLanguageChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val database = remember { FridgeDatabase.getInstance(context) }
    val dao = remember { database.foodItemDao() }
    val shoppingDao = remember { database.shoppingItemDao() }
    val favoriteDao = remember { database.recipeFavoriteDao() }
    val foodItems by dao.observeAll().collectAsState(initial = emptyList())
    val shoppingItems by shoppingDao.observeAll().collectAsState(initial = emptyList())
    val favoriteRows by favoriteDao.observeAll().collectAsState(initial = emptyList())
    val favorites = favoriteRows.mapNotNull { it.toRecipe() }
    val favoriteKeys = favoriteRows.map { it.recipeKey }.toSet()
    LaunchedEffect(favoriteDao) {
        val legacy = context.getSharedPreferences(LEGACY_FAVORITES_PREFS, Context.MODE_PRIVATE)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_LEGACY_FAVORITES_IMPORTED, false)) {
            importLegacyFavorites(legacy.getString("recipes", null), favoriteDao)
            legacy.edit().remove("recipes").remove("keys").apply()
            prefs.edit().putBoolean(KEY_LEGACY_FAVORITES_IMPORTED, true).apply()
        }
    }
    val recipeViewModel: RecipeViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !ExpiryReminders.canPostNotifications(context) &&
        !prefs.getBoolean(KEY_NOTIFICATIONS_ASKED, false)
    ) {
        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) {
            prefs.edit().putBoolean(KEY_NOTIFICATIONS_ASKED, true).apply()
        }
        LaunchedEffect(Unit) { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<FoodItem?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showScan by remember { mutableStateOf(false) }
    val french = copy.french

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Garde-Manger", fontWeight = FontWeight.Bold, color = Ink, fontSize = 21.sp)
                        Text(copy.tagline, color = MutedGreen, fontSize = 12.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Surface(shape = CircleShape, color = SoftCream) {
                            Icon(Icons.Default.Settings, contentDescription = copy.settings, tint = Ink, modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SoftCream) {
                val labels = listOf(copy.home, copy.inventory, copy.shopping, copy.recipes, copy.favorites)
                val icons = listOf(Icons.Default.Kitchen, Icons.Default.Search, Icons.Default.Checklist, Icons.AutoMirrored.Filled.MenuBook, Icons.Default.Favorite)
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (selectedTab) {
            0 -> HomeScreen(foodItems, copy, onAdd = { showAddDialog = true }, onViewInventory = { selectedTab = 1 }, modifier = contentModifier)
            1 -> InventoryScreen(
                items = foodItems,
                copy = copy,
                onAdd = { showAddDialog = true },
                onDelete = { item ->
                    scope.launch {
                        dao.delete(item)
                        val result = snackbar.showSnackbar(copy.deletedItem, actionLabel = copy.undo, withDismissAction = true)
                        if (result == SnackbarResult.ActionPerformed) dao.insert(item.copy(id = 0))
                    }
                },
                onEdit = { editingItem = it },
                onConsume = { item -> scope.launch { dao.update(item.copy(isConsumed = !item.isConsumed)) } },
                onScan = { showScan = true },
                onAddToShopping = { item ->
                    val productId = item.catalogProductId ?: GroceryCatalog.find(null, item.name)?.id
                    val label = item.localizedName(french)
                    if (isAlreadyOnShoppingList(shoppingItems, productId, label)) {
                        scope.launch { snackbar.showSnackbar(copy.alreadyOnList) }
                    } else {
                        scope.launch {
                            shoppingDao.insert(
                                ShoppingItem(
                                    name = label,
                                    quantity = if (isOutOfStock(item.quantity)) "1" else item.quantity.ifBlank { "1" },
                                    catalogProductId = productId,
                                )
                            )
                        }
                    }
                },
                onAddMissingToShopping = { missing ->
                    scope.launch {
                        val names = missing.map { it.localizedName(french) }
                        val plan = planShoppingAdds(names, shoppingDao.getAllNow())
                        plan.toAdd.forEach { name ->
                            shoppingDao.insert(ShoppingItem(name = name, quantity = "1", catalogProductId = GroceryCatalog.find(null, name)?.id))
                        }
                        snackbar.showSnackbar(copy.shoppingAddResult(plan.toAdd.size, plan.skipped))
                    }
                },
                modifier = contentModifier,
            )
            2 -> ShoppingScreen(
                items = shoppingItems,
                copy = copy,
                onAdd = { name, quantity, catalogProductId ->
                    scope.launch {
                        val productId = catalogProductId ?: GroceryCatalog.find(null, name)?.id
                        if (isAlreadyOnShoppingList(shoppingDao.getAllNow(), productId, name)) {
                            snackbar.showSnackbar(copy.alreadyOnList)
                        } else {
                            shoppingDao.insert(ShoppingItem(name = name, quantity = quantity, catalogProductId = productId))
                        }
                    }
                },
                onToggle = { item -> scope.launch { shoppingDao.update(item.copy(isChecked = !item.isChecked)) } },
                onDelete = { item -> scope.launch { shoppingDao.delete(item) } },
                onClearChecked = { scope.launch { shoppingDao.clearChecked() } },
                modifier = contentModifier,
            )
            3 -> RecipesScreen(
                foodItems,
                copy,
                recipeViewModel,
                favoriteKeys,
                onToggleFavorite = { recipe -> scope.launch { toggleFavorite(favoriteDao, recipe) } },
                onAddMissing = { recipe ->
                    scope.launch {
                        val names = missingIngredients(recipe).map { it.name }
                        val plan = planShoppingAdds(names, shoppingDao.getAllNow())
                        plan.toAdd.forEach { name ->
                            shoppingDao.insert(ShoppingItem(name = name, quantity = "1", catalogProductId = GroceryCatalog.find(null, name)?.id))
                        }
                        snackbar.showSnackbar(copy.shoppingAddResult(plan.toAdd.size, plan.skipped))
                    }
                },
                contentModifier,
            )
            else -> FavoritesScreen(
                favorites = favorites,
                copy = copy,
                onRemove = { recipe -> scope.launch { favoriteDao.deleteByKey(favoriteKey(recipe.title)) } },
                modifier = contentModifier,
            )
        }
    }

    if (showSettings) SettingsDialog(copy, language, onLanguageChange, onDismiss = { showSettings = false })
    if (showScan) {
        ScanInventoryDialog(
            copy = copy,
            onDismiss = { showScan = false },
            onAddItems = { items ->
                scope.launch {
                    val plan = planScanMerge(dao.getAllNow(), items)
                    database.withTransaction {
                        plan.updates.forEach { dao.update(it) }
                        plan.inserts.forEach { dao.insert(it) }
                    }
                    showScan = false
                }
            },
        )
    }

    val editing = editingItem
    if (showAddDialog || editing != null) {
        AddFoodScreen(
            initial = editing,
            copy = copy,
            onDismiss = { showAddDialog = false; editingItem = null },
            onSave = { draft ->
                scope.launch {
                    if (editing == null) {
                        dao.insert(
                            FoodItem(
                                name = draft.name,
                                quantity = draft.quantity,
                                unit = draft.unit,
                                category = draft.category,
                                location = draft.location,
                                expiryDate = draft.expiryDate,
                                catalogProductId = draft.catalogProductId,
                            )
                        )
                    } else {
                        dao.update(
                            editing.copy(
                                name = draft.name,
                                quantity = draft.quantity,
                                unit = draft.unit,
                                category = draft.category,
                                location = draft.location,
                                expiryDate = draft.expiryDate,
                                catalogProductId = draft.catalogProductId,
                            )
                        )
                    }
                }
                showAddDialog = false
                editingItem = null
            },
        )
    }
}
