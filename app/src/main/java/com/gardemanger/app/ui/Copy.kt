package com.gardemanger.app.ui

import java.util.Locale

internal fun usesFrench(locale: Locale = Locale.getDefault()): Boolean = locale.language == "fr"

internal class Copy(val french: Boolean) {
    private fun t(en: String, fr: String) = if (french) fr else en

    val home = t("Home", "Accueil")
    val inventory = t("Inventory", "Inventaire")
    val shopping = t("Shopping", "Courses")
    val recipes = t("Recipes", "Recettes")
    val favorites = t("Favorites", "Favoris")
    val settings = t("Settings", "Réglages")
    val add = t("Add", "Ajouter")
    val cancel = t("Cancel", "Annuler")
    val delete = t("Delete", "Supprimer")
    val undo = t("Undo", "Annuler")
    val deletedItem = t("Removed from inventory", "Retiré de l'inventaire")
    val filterUseSoon = t("Use soon", "À utiliser")
    val filterHideUsed = t("Hide used", "Masquer les utilisés")
    fun clearChecked(count: Int) = if (french) "Effacer les $count cochés" else "Clear $count checked"
    val networkError = t(
        "Could not reach the AI service. Check your connection and try again.",
        "Impossible de joindre le service d'IA. Vérifiez votre connexion et réessayez.",
    )
    val markUsed = t("Mark as used", "Marquer comme utilisé")
    val markNotUsed = t("Mark as not used", "Marquer comme non utilisé")
    val close = t("Close", "Fermer")
    val saveFood = t("Save food", "Enregistrer")
    val saveChanges = t("Save changes", "Enregistrer")
    val privacy = t("Privacy policy", "Politique de confidentialité")
    val outOfStock = t("Out of stock", "Rupture de stock")
    val addToShopping = t("Add to shopping list", "Ajouter à la liste de courses")
    val alreadyOnList = t("Already on your shopping list", "Déjà sur la liste de courses")
    val noExpiry = t("No expiry date", "Pas de date limite")

    val welcomeTitle = t("Welcome to Garde-Manger", "Bienvenue dans Garde-Manger")
    val tagline = t("A little less waste, every day", "Un peu moins de gaspillage, chaque jour")
    val welcomeBody = t(
        "Keep what you have, shop for what you need, and ask for recipes from your kitchen.",
        "Gardez ce que vous avez, notez ce qu'il faut acheter, et demandez des recettes à partir de votre cuisine.",
    )
    val aiTitle = t("Recipes use an AI service", "Les recettes passent par un service d'IA")
    val aiBody = t(
        "When you generate recipes, the ingredients you select — name, quantity, unit and expiry date — and any dietary preferences are sent over HTTPS to the Garde-Manger server. That server forwards them to the configured AI model to write the recipes. If you scan a receipt or products, that photo is sent the same way so items can be suggested. Nothing from a photo is added until you confirm.",
        "Quand vous générez des recettes, les ingrédients choisis — nom, quantité, unité et date limite — et vos préférences alimentaires sont envoyés en HTTPS au serveur Garde-Manger. Ce serveur les transmet au modèle d'IA configuré, qui rédige les recettes. Si vous scannez un ticket ou des produits, la photo est envoyée de la même façon pour proposer des articles. Rien n'est ajouté tant que vous n'avez pas confirmé.",
    )
    val expiryNote = t(
        "Expiry dates are indicative. They are not a guarantee that food is safe to eat.",
        "Les dates limites sont indicatives. Elles ne garantissent pas qu'un aliment est propre à la consommation.",
    )
    val accept = t("Accept", "J'accepte")
    val settingsBody = t(
        "Recipe ideas and optional receipt or product photos use the AI service you accepted when you first opened Garde-Manger. Your inventory, shopping list and favorite recipes stay on this device.",
        "Les idées de recettes et les photos facultatives de tickets ou de produits utilisent le service d'IA accepté au premier lancement. L'inventaire, la liste de courses et les recettes favorites restent sur cet appareil.",
    )

    val inventoryTitle = t("Your inventory", "Votre inventaire")
    fun savedCount(count: Int) = if (french) "$count article${if (count == 1) "" else "s"} sur cet appareil" else "$count item${if (count == 1) "" else "s"} saved on this device"
    val searchInventory = t("Search food, category or location", "Rechercher un aliment, une catégorie ou un lieu")
    val emptyInventoryTitle = t("Your inventory is empty", "Votre inventaire est vide")
    val emptyInventoryBody = t(
        "Add the food you already have so it's easier to use it in time.",
        "Ajoutez ce que vous avez déjà pour y penser à temps.",
    )
    val noMatchTitle = t("No matching food", "Aucun aliment")
    val noMatchBody = t("Try another name, category or storage location.", "Essayez un autre nom, une catégorie ou un lieu.")
    val allLocations = t("All", "Tout")
    fun addOutOfStock(count: Int) = if (french) {
        "Ajouter les $count manquants"
    } else {
        "Add $count missing"
    }

    val language = t("Language", "Langue")
    val languageAuto = t("Device language", "Langue de l'appareil")
    val languageEnglish = t("English", "English")
    val languageFrench = t("Français", "Français")

    val shoppingTitle = t("Shopping list", "Liste de courses")
    val shoppingEmptyHint = t("Plan your next shop, one item at a time.", "Préparez les courses, un article à la fois.")
    fun remaining(count: Int) = if (french) "$count article${if (count == 1) "" else "s"} à prendre" else "$count items left to pick up"
    val searchGroceries = t("Search or add an item", "Rechercher ou ajouter un article")
    val quantityOptional = t("Quantity (optional)", "Quantité (facultatif)")
    fun addCustom(name: String) = if (french) "Ajouter « $name »" else "Add \"$name\""
    val listReady = t("Your list is ready", "Votre liste est prête")
    val listReadyBody = t("Add the things you need. Tick them off as you shop.", "Ajoutez ce qu'il vous faut. Cochez au fur et à mesure.")
    fun shoppingAddResult(added: Int, skipped: Int) = when {
        added == 0 && skipped > 0 -> if (french) "Déjà sur la liste de courses" else "Already on your shopping list"
        skipped == 0 -> if (french) {
            "$added article${if (added == 1) "" else "s"} ajouté${if (added == 1) "" else "s"} à la liste"
        } else {
            "$added item${if (added == 1) "" else "s"} added to your list"
        }
        else -> if (french) {
            "$added ajouté${if (added == 1) "" else "s"}, $skipped déjà présent${if (skipped == 1) "" else "s"}"
        } else {
            "$added added, $skipped already on your list"
        }
    }
    fun addMissingToShopping(count: Int) = if (french) {
        if (count == 1) "Ajouter l'ingrédient manquant" else "Ajouter les $count ingrédients manquants"
    } else {
        if (count == 1) "Add the missing ingredient to the list" else "Add $count missing ingredients to the list"
    }
    val inThreeDays = t("+3 days", "+3 j")
    val inOneWeek = t("+1 week", "+1 sem.")
    val inOneMonth = t("+1 month", "+1 mois")
    val clearDate = t("Clear date", "Effacer la date")

    val cookTitle = t("Cook with what you have", "Cuisiner avec ce que vous avez")
    val cookSubtitle = t(
        "AI recipe ideas using your inventory, prioritizing food that expires soon.",
        "Des idées de recettes à partir de votre inventaire, en priorité ce qui expire bientôt.",
    )
    val generating = t("Generating recipes…", "Préparation des recettes…")
    val generatingBody = t(
        "This usually takes about a minute. You can switch tabs; generation keeps running.",
        "Cela prend environ une minute. Vous pouvez changer d'onglet : la génération continue.",
    )
    val generate = t("Generate recipes", "Générer des recettes")
    val editSetup = t("Edit", "Modifier")
    val useAll = t("Use all inventory", "Tout l'inventaire")
    val chooseIngredients = t("Choose ingredients", "Choisir les ingrédients")
    val selectAll = t("Select all", "Tout sélectionner")
    val clear = t("Clear", "Effacer")
    val servings = t("Servings", "Portions")
    val preferences = t("Preferences (optional)", "Préférences (facultatif)")
    val preferencesHint = t("e.g. vegetarian, no nuts", "ex. végétarien, sans fruits à coque")
    fun selectedCount(selected: Int, total: Int) = if (french) {
        "$selected sur $total ingrédients"
    } else {
        "$selected of $total ingredients selected"
    }
    val needFood = t("Add food to your inventory to generate recipes.", "Ajoutez des aliments pour générer des recettes.")
    val needChoice = t("Choose at least one ingredient, or use all inventory.", "Choisissez au moins un ingrédient, ou utilisez tout l'inventaire.")
    val noRecipes = t("No recipes were returned. Please try again.", "Aucune recette n'a été renvoyée. Réessayez.")
    val viewFull = t("View full recipe", "Voir la recette")
    val ingredients = t("Ingredients", "Ingrédients")
    val method = t("Method", "Préparation")
    val notInInventory = t("(not in inventory)", "(pas dans l'inventaire)")
    val usesSoon = t("Uses food that expires soon", "Utilise un aliment qui expire bientôt")
    fun recipeCount(count: Int) = if (french) "$count recette${if (count == 1) "" else "s"}" else "$count recipes"

    val addFood = t("Add food", "Ajouter un aliment")
    val editFood = t("Edit food", "Modifier l'aliment")
    val searchCatalog = t("Search the catalog", "Rechercher dans le catalogue")
    val customItem = t("Custom item", "Article personnalisé")
    val customHint = t("Not in the catalog? Type your own.", "Pas dans le catalogue ? Saisissez-le.")
    val quantity = t("Quantity", "Quantité")
    val quantityHint = t("Use 0 for out of stock", "0 pour une rupture de stock")
    val unit = t("Unit", "Unité")
    val category = t("Category", "Catégorie")
    val keepIn = t("Keep it in", "Ranger dans")
    val bestBefore = t("Best before (YYYY-MM-DD)", "Date limite (AAAA-MM-JJ)")
    val bestBeforeHint = t("Optional", "Facultatif")
    val pickDate = t("Choose a date", "Choisir une date")
    val ok = t("OK", "OK")
    val foodName = t("Food name", "Nom de l'aliment")
    val nameRequired = t("Please enter a food name.", "Indiquez un nom.")
    val badQuantity = t("Enter a quantity of 0 or more.", "Indiquez une quantité supérieure ou égale à 0.")
    val badDate = t("Use a valid date in YYYY-MM-DD format.", "Utilisez une date AAAA-MM-JJ valide.")

    val yourKitchen = t("YOUR KITCHEN, IN SYNC", "VOTRE CUISINE, À JOUR")
    val hero = t("Good food\nshouldn't go to waste.", "La bonne nourriture\nne devrait pas se perdre.")
    val heroBody = t(
        "Keep track of what you have and what to enjoy next.",
        "Gardez un œil sur ce que vous avez et sur ce qu'il faut utiliser.",
    )
    val inKitchen = t("IN YOUR KITCHEN", "DANS LA CUISINE")
    val useSoon = t("USE SOON", "À UTILISER")
    fun items(count: Int) = if (french) "$count article${if (count == 1) "" else "s"}" else "$count item${if (count == 1) "" else "s"}"
    val startFridge = t("Start with your fridge", "Commencez par le frigo")
    val across = t("Across your fridge and pantry", "Frigo, congélateur et placard")
    val nothingUrgent = t("Nothing urgent right now", "Rien d'urgent pour le moment")
    val checkDates = t("Check dates and plan a meal", "Vérifiez les dates et prévoyez un repas")
    val useSoonTitle = t("Use soon", "À utiliser bientôt")
    val useSoonHint = t("A little nudge to help reduce waste", "Un rappel pour limiter le gaspillage")
    val viewAll = t("View all", "Tout voir")
    val habit = t("A good habit starts small.", "Une bonne habitude commence petit.")

    val favoritesTitle = t("Favorite recipes", "Recettes favorites")
    val favoritesSubtitle = t("Recipes you want to keep and cook again.", "Les recettes que vous voulez refaire.")
    val favoritesEmptyTitle = t("No favorites yet", "Pas encore de favoris")
    val favoritesEmptyBody = t("Tap the heart on a recipe and it will stay here.", "Touchez le cœur d'une recette pour la garder ici.")
    val removeFavorite = t("Remove favorite", "Retirer des favoris")
    val saveFavorite = t("Save recipe", "Enregistrer la recette")
    val savedFavorite = t("Saved in favorites", "Dans les favoris")

    val scanFood = t("Scan a receipt or products", "Scanner un ticket ou des produits")
    val scanTitle = t("Scan food or a receipt", "Scanner un aliment ou un ticket")
    val scanBody = t(
        "Take a photo or choose one from your gallery. Garde-Manger suggests products before adding anything.",
        "Prenez une photo ou choisissez-en une. Garde-Manger propose des produits avant d'ajouter quoi que ce soit.",
    )
    val receipt = t("Receipt", "Ticket")
    val products = t("Products", "Produits")
    val takePhoto = t("Take photo", "Prendre une photo")
    val choosePhoto = t("Choose photo", "Choisir une photo")
    val analyzing = t("Analyzing…", "Analyse…")
    val scanFailed = t("Could not analyze the photo.", "Impossible d'analyser la photo.")
    val scanEmpty = t("No food items were found. Try a clearer photo.", "Aucun aliment trouvé. Essayez une photo plus nette.")
    val scanReview = t("Review before adding", "Vérifiez avant d'ajouter")
    val addToInventory = t("Add to inventory", "Ajouter à l'inventaire")
    val noCamera = t("No camera app is available on this device.", "Aucune application appareil photo n'est disponible.")
    val noPhoto = t("No photo was selected.", "Aucune photo n'a été choisie.")
    val photoUnreadable = t("That photo could not be read. Try another one.", "Cette photo n'a pas pu être lue. Essayez-en une autre.")
    val photoTooLarge = t("That photo is too large. Try another picture.", "Cette photo est trop grande. Essayez-en une autre.")
    val removeSuggestion = t("Remove", "Retirer")
}
