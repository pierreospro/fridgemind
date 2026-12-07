# Garde-Manger privacy policy / Politique de confidentialité

Last updated / Dernière mise à jour: 23 November 2026 / 23 novembre 2026

The public page for the Play listing and the in-app link is the HTML version of this policy: [https://pierreospro.github.io/fridgemind/privacy.html](https://pierreospro.github.io/fridgemind/privacy.html). The Pages site is published from the `gh-pages` branch: a landing page with the test APK download at the root, this policy at `privacy.html`. This file is the same policy in Markdown.

---

# English

Garde-Manger is an Android app that helps you track food at home, keep a shopping list, and ask for recipe ideas. You can also scan a receipt or a product photo to suggest items for your inventory. There is no account. This policy says what stays on your device and what is sent when you use the AI features.

## Who publishes the app

Garde-Manger is published by Pierre Quillet, trading as Seinely, 25 Boulevard de l'Yser, 76000 Rouen, France. The Android application id is `com.gardemanger.app`. Recipe, scan and image requests go to the Garde-Manger backend at `https://fridgemind-api.34-155-135-153.sslip.io`. Contact: `contact@seinely.com`.

## Data stored on your device

The following stays in the app's private storage on your phone:

- **Inventory:** food name, quantity, unit, category, storage location (the labels in the app are Fridge, Freezer, and Pantry), expiry date if you enter one, whether you marked the item as used, when it was added, and, if you generate one, the file name of a product image.
- **Shopping list:** item name, quantity, whether it is checked, and when it was added. The shopping list is not sent to the Garde-Manger server.
- **Generated product images**, saved as files in the app's private storage.
- **A flag** remembering that you have already accepted the privacy notice shown when you first open the app (or the older notice shown before the first recipe request).

Dietary preferences typed on the Recipes screen are not saved in the on-device inventory. They are sent only as part of a recipe request.

Android Auto Backup is turned off (`android:allowBackup="false"`). Garde-Manger does not copy the inventory or shopping list into Android cloud backup. Uninstalling the app deletes this on-device data.

The app requests Internet access. To scan a receipt or products with the camera, it also asks for the Camera permission when you tap **Take photo**. You can refuse that permission and still choose a photo with the system photo picker. The app does not request access to your full photo library, to contacts, or to location.

## Recipe requests

When you tap **Generate recipes**, Garde-Manger sends an HTTPS request to `https://fridgemind-api.34-155-135-153.sslip.io/api/recipes`. The message contains:

- the ingredients included in the request: name, quantity, unit, and expiry date when you have entered one;
- the number of servings;
- the dietary preferences you typed, if any (this can include allergies or foods you want to avoid);
- a language hint, currently the value `Auto`, so the recipe can follow the language of your ingredient names.

The backend forwards that information to the configured AI provider (FreeLLMAPI or OpenRouter, depending on the server configuration). That provider may route the request to a third-party model to write the recipes. Provider API keys stay on the server. They are not in the app.

The backend is not built to store your inventory or preferences in an account or database. It uses them to produce the recipe response. The AI provider and any model it routes to process the prompt under their own terms and may keep it according to those terms. Server logs may record technical errors, such as a provider status code. They are not a profile of you.

Before the first recipe request, the app explains this and links to this policy. The request is sent only if you choose Continue.

## Receipt and product scans

Scanning is optional. You choose **Receipt** or **Products**, then take a photo with the camera or pick an existing photo with the system photo picker. The first time you open the app, a notice explains that a scan photo is sent in the same way as a recipe request, and it links to this policy.

When you send a photo to be analyzed, Garde-Manger resizes and re-encodes it as a JPEG on your device (the longest side is reduced to 1,600 pixels). That new file does not include the original photo's EXIF metadata, such as a location tag. The photo is kept only as a temporary file in the app's cache, and that file is deleted when the analysis finishes. The photo itself is not saved in your inventory.

Garde-Manger then sends an HTTPS request to `https://fridgemind-api.34-155-135-153.sslip.io/api/scan`. The message contains:

- a mode, either `receipt` or `products`;
- the re-encoded JPEG photo, sent as Base64.

The backend forwards that image and a short instruction to the configured vision AI provider (FreeLLMAPI or OpenRouter, depending on the server configuration). That provider may route the request to a third-party model to read the receipt or identify visible food products. Provider API keys stay on the server. They are not in the app.

The backend is not built to store your photo in an account or database. It uses the image to produce a list of suggested items (name, quantity, unit, category and storage location) and returns that list to the app. The provider and any model it routes to process the photo under their own terms and may keep it according to those terms. Server logs may record technical errors, such as a provider status code. They are not a copy of your photo and are not a profile of you.

Nothing is added to your inventory until you review the suggestions, remove any you do not want, and confirm. You can dismiss the scan without adding anything.

## Optional product images

If you tap **Generate photo** or **Refresh photo** on an inventory item, Garde-Manger sends the product name and category over HTTPS to `https://fridgemind-api.34-155-135-153.sslip.io/api/product-image`. The backend forwards them to the configured image API, which returns an illustration. Garde-Manger saves that illustration only on your device. This feature is not a scan: it does not upload a photo you took.

## Accounts, advertising, and selling data

- Garde-Manger has no account, sign-in, or user id.
- Garde-Manger does not show ads and does not include an advertising SDK.
- Garde-Manger does not sell your data and does not share it for advertising.

## Crash reports

The app includes the Sentry Android SDK so crashes can be diagnosed. The SDK starts only when the build was given a Sentry DSN (a project address) through a Gradle property, an environment variable, or a gitignored `local.properties` entry. That DSN is not stored in the source repository. Builds without a DSN, including a default debug build from this source, do not send crash reports.

When a DSN is configured, a crash can send diagnostic information to Sentry, such as the stack trace, app version, device model, and Android version. The app does not enable personal-data collection, performance tracing, automatic session tracking, or crash screenshots. There is no account id to attach. Sentry stores reports under its own terms. Crash reports are not used for advertising.

## Expiry dates

Expiry dates are the dates you type in. They are indicative. They are a reminder to help you plan, not a guarantee that food is safe to eat. Use your own judgment.

## Contact

Questions about this policy or about data sent by Garde-Manger can be sent to `contact@seinely.com`, Pierre Quillet, trading as Seinely, 25 Boulevard de l'Yser, 76000 Rouen, France.

## Changes

If this policy changes, the date at the top will change. The notice in the app links to the HTML page.

---

# Français

Garde-Manger est une application Android pour suivre les aliments à la maison, tenir une liste de courses et demander des idées de recettes. Vous pouvez aussi scanner un ticket ou une photo de produits pour proposer des articles dans l'inventaire. Il n'y a pas de compte. Cette politique décrit ce qui reste sur l'appareil et ce qui est envoyé lorsque vous utilisez les fonctions d'IA.

## Qui publie l'application

Garde-Manger est publiée par Pierre Quillet, sous le nom commercial Seinely, 25, boulevard de l'Yser, 76000 Rouen, France. L'identifiant d'application Android est `com.gardemanger.app`. Les demandes de recettes, de scan et d'images partent vers le serveur Garde-Manger à l'adresse `https://fridgemind-api.34-155-135-153.sslip.io`. Contact : `contact@seinely.com`.

## Données conservées sur l'appareil

Les éléments suivants restent dans le stockage privé de l'application, sur votre téléphone :

- **Inventaire :** nom de l'aliment, quantité, unité, catégorie, lieu de stockage (les libellés dans l'application sont Fridge, Freezer et Pantry), date de péremption si vous en indiquez une, indication que l'aliment a été marqué comme consommé, date d'ajout, et, si vous en générez une, le nom du fichier de l'image du produit.
- **Liste de courses :** nom, quantité, case cochée ou non, date d'ajout. La liste de courses n'est pas envoyée au serveur Garde-Manger.
- **Images de produits générées**, enregistrées dans le stockage privé de l'application.
- **Un indicateur** mémorisant que vous avez déjà accepté l'information de confidentialité affichée à la première ouverture de l'application (ou l'ancienne information affichée avant la première demande de recettes).

Les préférences alimentaires saisies sur l'écran Recipes ne sont pas enregistrées dans l'inventaire de l'appareil. Elles ne sont envoyées que dans une demande de recettes.

La sauvegarde automatique Android est désactivée (`android:allowBackup="false"`). Garde-Manger ne copie pas l'inventaire ni la liste de courses vers une sauvegarde cloud Android. Désinstaller l'application supprime ces données de l'appareil.

L'application demande l'accès à Internet. Pour scanner un ticket ou des produits avec l'appareil photo, elle demande aussi l'autorisation d'utiliser l'appareil photo lorsque vous appuyez sur **Prendre une photo**. Vous pouvez refuser cette autorisation et quand même choisir une photo avec le sélecteur de photos du système. L'application ne demande pas l'accès à l'ensemble de votre galerie, ni aux contacts, ni à la localisation.

## Demandes de recettes

Lorsque vous appuyez sur **Generate recipes**, Garde-Manger envoie une requête en HTTPS à `https://fridgemind-api.34-155-135-153.sslip.io/api/recipes`. Le message contient :

- les ingrédients inclus dans la demande : nom, quantité, unité, et date de péremption lorsque vous en avez saisi une ;
- le nombre de portions ;
- les préférences alimentaires que vous avez tapées, le cas échéant (cela peut inclure des allergies ou des aliments à éviter) ;
- une indication de langue, actuellement la valeur `Auto`, afin que la recette puisse suivre la langue des noms d'ingrédients.

Le serveur transmet ces informations au fournisseur d'IA configuré (FreeLLMAPI ou OpenRouter, selon la configuration du serveur). Ce fournisseur peut router la demande vers un modèle tiers pour rédiger les recettes. Les clés d'API des fournisseurs restent sur le serveur. Elles ne sont pas dans l'application.

Le serveur n'est pas conçu pour enregistrer votre inventaire ou vos préférences dans un compte ou une base de données. Il s'en sert pour produire la réponse. Le fournisseur d'IA et tout modèle vers lequel il route traitent le message selon leurs propres conditions et peuvent le conserver selon ces conditions. Les journaux du serveur peuvent noter des erreurs techniques, par exemple un code de statut du fournisseur. Ils ne constituent pas un profil vous concernant.

Avant la première demande de recettes, l'application explique cet envoi et renvoie vers cette politique. La demande n'est envoyée que si vous choisissez Continue.

## Scan de tickets et de produits

Le scan est facultatif. Vous choisissez **Ticket** ou **Produits**, puis vous prenez une photo avec l'appareil ou vous en choisissez une avec le sélecteur de photos du système. Lors de la première ouverture de l'application, une information explique qu'une photo de scan est envoyée de la même façon qu'une demande de recettes, et renvoie vers cette politique.

Lorsque vous envoyez une photo à analyser, Garde-Manger la redimensionne et la réencode en JPEG sur l'appareil (le plus grand côté est réduit à 1 600 pixels). Ce nouveau fichier ne reprend pas les métadonnées EXIF de la photo d'origine, par exemple une balise de localisation. La photo n'est conservée que comme fichier temporaire dans le cache de l'application, et ce fichier est supprimé à la fin de l'analyse. La photo elle-même n'est pas enregistrée dans l'inventaire.

Garde-Manger envoie ensuite une requête en HTTPS à `https://fridgemind-api.34-155-135-153.sslip.io/api/scan`. Le message contient :

- un mode, `receipt` ou `products` ;
- la photo JPEG réencodée, envoyée en Base64.

Le serveur transmet cette image et une courte instruction au fournisseur d'IA de vision configuré (FreeLLMAPI ou OpenRouter, selon la configuration du serveur). Ce fournisseur peut router la demande vers un modèle tiers pour lire le ticket ou identifier les aliments visibles. Les clés d'API des fournisseurs restent sur le serveur. Elles ne sont pas dans l'application.

Le serveur n'est pas conçu pour enregistrer votre photo dans un compte ou une base de données. Il s'en sert pour produire une liste d'articles proposés (nom, quantité, unité, catégorie et lieu de stockage) et renvoie cette liste à l'application. Le fournisseur et tout modèle vers lequel il route traitent la photo selon leurs propres conditions et peuvent la conserver selon ces conditions. Les journaux du serveur peuvent noter des erreurs techniques, par exemple un code de statut du fournisseur. Ils ne constituent pas une copie de votre photo, ni un profil vous concernant.

Rien n'est ajouté à l'inventaire tant que vous n'avez pas relu les suggestions, retiré celles que vous ne souhaitez pas, et confirmé. Vous pouvez fermer le scan sans rien ajouter.

## Images de produits, en option

Si vous appuyez sur **Generate photo** ou **Refresh photo** pour un aliment, Garde-Manger envoie le nom du produit et sa catégorie en HTTPS à `https://fridgemind-api.34-155-135-153.sslip.io/api/product-image`. Le serveur les transmet à l'API d'images configurée, qui renvoie une illustration. Garde-Manger n'enregistre cette illustration que sur votre appareil. Cette fonction n'est pas un scan : elle n'envoie pas une photo que vous auriez prise.

## Compte, publicité et vente de données

- Garde-Manger n'a pas de compte, de connexion, ni d'identifiant utilisateur.
- Garde-Manger n'affiche pas de publicité et n'inclut pas de kit publicitaire.
- Garde-Manger ne vend pas vos données et ne les partage pas à des fins publicitaires.

## Rapports de plantage

L'application inclut le SDK Android Sentry afin de pouvoir diagnostiquer les plantages. Le SDK ne démarre que si la compilation a reçu un DSN Sentry (une adresse de projet) par une propriété Gradle, une variable d'environnement, ou une entrée de `local.properties` ignorée par Git. Ce DSN n'est pas dans le dépôt source. Les compilations sans DSN, y compris une compilation de débogage par défaut à partir de ce code, n'envoient aucun rapport de plantage.

Lorsqu'un DSN est configuré, un plantage peut envoyer à Sentry des informations de diagnostic, comme la trace d'appels, la version de l'application, le modèle de l'appareil et la version d'Android. L'application n'active pas la collecte de données personnelles, le suivi de performance, le suivi automatique de session ni les captures d'écran de plantage. Il n'y a pas d'identifiant de compte à joindre. Sentry conserve les rapports selon ses propres conditions. Les rapports de plantage ne servent pas à la publicité.

## Dates de péremption

Les dates de péremption sont celles que vous saisissez. Elles sont indicatives. Elles servent de rappel pour organiser les repas, et non de garantie qu'un aliment est propre à la consommation. Fiez-vous à votre jugement.

## Contact

Les questions relatives à cette politique ou aux données envoyées par Garde-Manger peuvent être adressées à `contact@seinely.com`, Pierre Quillet, sous le nom commercial Seinely, 25, boulevard de l'Yser, 76000 Rouen, France.

## Modifications

Si cette politique change, la date en tête de page change aussi. L'information dans l'application renvoie vers la page HTML.
