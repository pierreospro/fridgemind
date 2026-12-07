# Data safety — réponses pour la Play Console

Réponses proposées pour **Policy → App content → Data safety**, d'après le code de l'application, le serveur et `docs/privacy-policy.md`. Les libellés anglais entre parenthèses sont ceux du formulaire Play. À relire dans la console au moment de la saisie : Google reformule parfois les questions.

Date de vérification des pages OpenRouter citées plus bas : 12 novembre 2026. Cette version a été mise à jour le 23 novembre 2026 pour le scan de tickets et de produits (branche `main` actuelle), à partir du brouillon de la pull request #4. L'URL du serveur dans l'application est désormais `https://fridgemind-api.34-155-135-153.sslip.io`. Aucun envoi réel vers OpenRouter ou Sentry n'a été capturé pour ce document, et le réglage du compte OpenRouter n'est pas dans le dépôt.

## Réponses courtes

| Question Play | Réponse |
| --- | --- |
| Does your app collect or share any of the required user data types? | **Yes** |
| Is all of the user data collected by your app encrypted in transit? | **Yes** |
| Do users create an account? | **No** |
| Is data processed ephemerally? | **No** pour tout ce qui part de l'appareil |
| Data sold? | **No** |
| Used for advertising? | **No** |
| Account required to use the app? | **No** |

Ne pas cocher « users can request that their data be deleted » comme engagement déjà en place. Il n'y a pas d'adresse de contact opérationnelle (le texte de la politique est encore le placeholder, laissé tel quel) et il n'existe pas de parcours pour faire effacer un prompt déjà transmis à OpenRouter ou à un fournisseur de modèle. Voir la section Suppression.

## Ce qui reste sur l'appareil

Room (`fridgemind.db`) et le stockage privé de l'application. `android:allowBackup="false"`. Aucune copie vers la sauvegarde cloud Android.

| Donnée | Où | Envoyée telle quelle ? |
| --- | --- | --- |
| Inventaire : nom, quantité, unité, catégorie, emplacement, date de péremption, consommé ou non, date d'ajout, chemin d'image | Appareil | Non. Une demande de recettes n'envoie que nom, quantité, unité et date de péremption des aliments non consommés qui sont inclus. Pas la catégorie, pas l'emplacement, pas l'image, pas la liste de courses. |
| Liste de courses : nom, quantité (colonne, voir plus bas), cochée ou non, date d'ajout | Appareil | Non. Aucun appel réseau sur cet écran. |
| Préférences alimentaires | Mémoire de l'écran Recipes seulement | Oui, dans la demande de recettes, si l'utilisateur en a tapé. Pas écrites dans la base. |
| Indicateur « notice recettes déjà acceptée » | SharedPreferences | Non |
| Recherche dans l'inventaire | Filtre local | Non. Ne pas déclarer *In-app search history*. |

Emplacements proposés par l'application, et seulement ceux-là : **Fridge**, **Freezer**, **Pantry**.

Permissions demandées dans le manifeste : **Internet** et **Camera**. La fonction caméra est optionnelle (`android.hardware.camera` required=false). Pour choisir une photo existante, l'application utilise le sélecteur de photos du système (`PickVisualMedia`) : il n'y a pas de permission galerie large (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`) dans le manifeste source. Pas de contacts, de localisation, ni de `AD_ID` dans le manifeste source.

## Données à déclarer

Play compte comme collecte toute donnée qui quitte l'appareil, même si elle n'est pas gardée ensuite.

### 1. App activity → Other user-generated content

Contenu de `POST https://fridgemind-api.34-155-135-153.sslip.io/api/recipes`, uniquement lorsque l'utilisateur appuie sur **Generate recipes**. La première fois, la requête part seulement s'il choisit **Continue**. **Not now** n'envoie rien.

| Champ | Détail |
| --- | --- |
| Ingrédients inclus | nom, quantité, unité, date de péremption si elle a été saisie. Les aliments marqués consommés sont exclus. Soit tout l'inventaire encore disponible, soit la sélection. |
| Portions | entier choisi dans l'app, de 1 à 12, défaut 2 |
| Préférences | texte libre. L'exemple affiché est « vegetarian, no nuts ». La politique et le prompt serveur indiquent que ce texte peut décrire une allergie ou un aliment à éviter. |
| Langue | la valeur fixe `Auto` |

| Case Play | Réponse |
| --- | --- |
| Collected | Yes |
| Shared | **Yes** — voir Partage |
| Ephemeral | **No** |
| Required / optional | Optional. L'inventaire et la liste de courses fonctionnent sans cette demande. |
| Purpose | App functionality |

### 2. Health and fitness → Health info

À déclarer aussi, par prudence. Il n'y a pas de formulaire médical séparé. Le même champ libre de préférences peut contenir une allergie ou un régime à caractère médical, et la politique de confidentialité le dit. Même envoi, même moment, même destinataires que le type ci-dessus. Optional. Purpose : App functionality. Ephemeral : No. Shared : Yes, même raisonnement.

Si, le jour de la saisie, Play considère qu'un champ libre « végétarien / aliment à éviter » n'est pas *Health info*, le type *Other user-generated content* couvre déjà le texte. Déclarer les deux évite de sous-déclarer. Ce n'est pas une application médicale.

### 3. App activity → Other user-generated content (nom et catégorie d'un aliment)

L'écran Inventaire affiche **Generate photo** ou **Refresh photo**. Un appui envoie `productName` et `category` en HTTPS vers `/api/product-image`. Cela ne dépend pas d'une demande de recettes.

Ce n'est pas une fonction à présenter sur la fiche. Côté serveur, l'image n'est générée que si `OPENROUTER_IMAGE_MODEL` est défini. Sinon le serveur répond 503 et n'appelle pas OpenRouter. **La donnée a quand même quitté le téléphone** et atteint le serveur Garde-Manger.

| Case Play | Réponse |
| --- | --- |
| Collected | Yes, à l'appui sur le bouton |
| Shared | Yes si `OPENROUTER_IMAGE_MODEL` est défini en production, parce que le serveur transmet alors le nom et la catégorie à l'API d'images OpenRouter. No pour le fournisseur d'images si cette variable est absente : la requête s'arrête sur le serveur Garde-Manger. **À vérifier sur le serveur de production avant de cocher.** En attendant, la réponse prudente est Yes. |
| Ephemeral | No |
| Optional | Yes |
| Purpose | App functionality |

Ce chemin **Generate photo / Refresh photo** n'envoie toujours que le nom et la catégorie, pas une photo prise par l'utilisateur. Le scan de ticket ou de produits, lui, envoie une photo : voir la section 6.

### 4. App info and performance → Crash logs — seulement si le AAB contient un DSN

`io.sentry:sentry-android:8.62.0` est dans l'application. Le SDK ne démarre que si `SENTRY_DSN` est injecté à la compilation (propriété Gradle, variable d'environnement, ou `local.properties`). Aucun DSN n'est dans le dépôt. Une compilation sans DSN n'envoie pas de rapport.

| Build envoyé sur Play | Réponse |
| --- | --- |
| Sans DSN | Ne pas déclarer les journaux de plantage. |
| Avec DSN | **Collected : Yes.** Purpose : Analytics (diagnostic de plantage, pas de publicité). Optional : No. L'application ne propose pas de réglage pour refuser l'envoi. Ephemeral : No. Shared : No au sens Play, si Sentry ne fait que traiter ces rapports pour le développeur. Le confirmer dans le contrat Sentry avant de cocher No. |

Réglages dans `Garde-MangerApplication` : pas de `sendDefaultPii` (le défaut du SDK reste false tant que `dataCollection` n'est pas configuré, et il ne l'est pas), `tracesSampleRate` non activé, suivi de session automatique désactivé, captures d'écran de plantage désactivées. Le code de l'application n'attache pas le corps des requêtes recettes à Sentry.

### 5. Device or other IDs — même condition que le DSN

La documentation Android de Sentry décrit un identifiant d'installation aléatoire, créé une fois par installation, envoyé même lorsque `sendDefaultPii` est false, et indépendant du réglage Data Collection. L'application ne le désactive pas. Ce n'est pas l'identifiant publicitaire Android, et ce n'est pas un identifiant de compte.

Si le AAB est compilé avec un DSN, déclarer **Device or other IDs**, collecté, finalité Analytics, non éphémère. Partage : même réponse que pour Sentry ci-dessus.

La politique de confidentialité ne mentionne pas cet identifiant. Voir les écarts en fin de fichier. Aucun plantage n'a été capturé ici pour lire le payload exact.


### 6. Photos and videos → Photos

Contenu de `POST https://fridgemind-api.34-155-135-153.sslip.io/api/scan`, uniquement lorsque l'utilisateur envoie une photo à analyser (bouton **Take photo** ou **Choose photo**, après avoir choisi le mode Receipt ou Products). Facultatif : l'inventaire et la liste de courses fonctionnent sans ce scan. La première ouverture de l'application explique que la photo est envoyée comme une demande de recettes.

Ce qui part :

- un mode, `receipt` ou `products` ;
- une photo JPEG, redimensionnée sur l'appareil (plus grand côté réduit à 1 600 pixels), réencodée (les métadonnées EXIF d'origine, par exemple une balise de localisation, ne sont pas reprises), envoyée en Base64.

Le fichier temporaire reste dans le cache de l'application et est supprimé à la fin de l'analyse. La photo n'est pas enregistrée dans l'inventaire. Rien n'est ajouté à l'inventaire tant que l'utilisateur n'a pas relu les suggestions, éventuellement retiré des lignes, et confirmé.

Le serveur Garde-Manger n'est pas conçu pour stocker la photo dans un compte ou une base. Il la transmet, avec une courte instruction, au fournisseur d'IA de vision configuré (`FREELLMAPI_API_KEY` / `FREELLMAPI_BASE_URL` / `FREELLMAPI_VISION_MODEL`, ou à défaut `OPENROUTER_API_KEY` et `https://openrouter.ai/api/v1`). Ce fournisseur peut router la requête vers un modèle tiers. Les journaux applicatifs de `api/scan.js` notent des erreurs techniques (statut, message d'erreur), pas la photo elle-même.

| Case Play | Réponse |
| --- | --- |
| Collected | **Yes** — la photo quitte l'appareil. |
| Shared | **Yes** — avec le fournisseur d'IA de vision configuré (FreeLLMAPI ou OpenRouter) et le modèle tiers éventuellement routé, pour App functionality. Même raisonnement que pour les recettes : ne pas traiter comme éphémère. |
| Ephemeral | **No** |
| Required / optional | Optional |
| Purpose | App functionality |
| Encrypted in transit | Yes |

Ne pas cocher une promesse de suppression pour une photo déjà transmise au fournisseur, tant qu'il n'existe pas de parcours réel pour la faire effacer chez ce fournisseur. L'adresse de contact de la politique est `contact@seinely.com`.

## À ne pas déclarer

Nom, adresse e-mail, téléphone, identifiant de compte, adresse postale, localisation, contacts, messages, infos financières, identifiant publicitaire, historique de recherche, liste des applications installées. Aucun SDK publicitaire et aucun Firebase dans les dépendances Gradle. La liste de courses et l'inventaire complet ne sont pas téléversés.

## Partage

Play traite comme un partage un transfert à un tiers qui utilise la donnée pour ses propres fins. Un sous-traitant qui ne fait qu'exécuter l'instruction du développeur n'est en principe pas un « sharing ». Cette exception ne tient pas si le tiers entraîne ses modèles ou réutilise les prompts pour son propre produit.

Constaté dans le code et dans les pages publiques d'OpenRouter le 12 novembre 2026 :

- Sur `main`, `api/recipes.js` envoie le prompt via `resolveChatProvider` : FreeLLMAPI ou OpenRouter, selon la configuration du serveur. Si OpenRouter est utilisé, le modèle est `OPENROUTER_RECIPE_MODEL`, ou `openrouter/free` si la variable est absente. La requête ne fixe pas de routage « zero data retention » ni `data_collection: deny`.
- `api/scan.js` envoie la photo JPEG (data URL) à l'API chat du fournisseur configuré (FreeLLMAPI en priorité, sinon OpenRouter, modèle `FREELLMAPI_VISION_MODEL` ou `auto`).
- La politique OpenRouter (mise à jour indiquée : 31 août 2026) dit que les inputs sont transmis au fournisseur de modèle choisi ou routé, que les pratiques diffèrent selon le fournisseur, et que certains fournisseurs peuvent conserver les inputs et les utiliser pour l'entraînement. Elle dit aussi qu'OpenRouter lui-même n'utilise pas les inputs et outputs pour entraîner ses propres modèles, dans la section Enterprise and API Users.
- Le guide « Data collection » d'OpenRouter dit qu'OpenRouter ne stocke pas le contenu des prompts et des réponses, sauf opt-in (journal privé des inputs/outputs, ou usage par OpenRouter), ou contenu signalé comme CSAM potentiel. OpenRouter conserve des métadonnées (jetons, latence, modèle). La conservation par le fournisseur de modèle est un sujet séparé. Le guide « Provider logging » décrit des durées variables : rétention zéro, rétention de sécurité (souvent citée à 30 jours, sans entraînement), ou durée inconnue, et certains fournisseurs entraînent.
- Le réglage du compte OpenRouter (opt-out d'entraînement, distinct pour les modèles gratuits et payants) n'est pas dans ce dépôt. Il n'a pas été vérifié.

**Réponse recommandée : Yes, data is shared**, avec le fournisseur d'IA configuré (FreeLLMAPI ou OpenRouter) et le fournisseur de modèle qui traite la requête, pour App functionality. Ce n'est pas une vente, et ce n'est pas pour la publicité.

Ne pas répondre « processed ephemerally ». Ne pas écrire « conservé 30 jours » comme si c'était la durée Garde-Manger : 30 jours est une durée publiée par certains fournisseurs, pas une durée garantie par ce code. Le fournisseur effectif n'est pas fixé dans le dépôt.

Le serveur Garde-Manger ne écrit pas l'inventaire dans une base. Les journaux applicatifs de `api/recipes.js`, `api/product-image.js` et `api/scan.js` enregistrent des erreurs techniques (statut HTTP, code d'erreur, éventuellement un message ou une raison de fin), pas la liste d'ingrédients ni la photo. Les journaux de la plateforme d'hébergement n'ont pas été inspectés.

## Chiffrement

Les URL codées dans l'application sont en HTTPS : `https://fridgemind-api.34-155-135-153.sslip.io` et, côté serveur, le fournisseur configuré (FreeLLMAPI ou `https://openrouter.ai`). Le manifeste ne met pas `usesCleartextTraffic` à true. `targetSdk` est 36, donc Android bloque le HTTP en clair par défaut. Réponse : **encrypted in transit : Yes**.

L'application ne chiffre pas elle-même la base Room au-delà du stockage privé Android. Play demande le transit pour cette case, pas un chiffrement applicatif au repos.

## Compte et suppression

- Création de compte : **No**. Pas d'écran de connexion, pas d'identifiant utilisateur dans l'application.
- Supprimer un aliment, une ligne de courses, ou désinstaller l'application (ou vider son stockage) efface les données locales. La sauvegarde Android est désactivée.
- Il n'y a pas de bouton « effacer ce qui a été envoyé à l'IA ». L'adresse de contact de la politique est désormais `contact@seinely.com`. Cela ne suffit pas, à elle seule, à cocher une promesse de suppression pour un prompt ou une photo déjà transmis au fournisseur d'IA, tant qu'il n'existe pas de parcours réel pour les faire effacer chez ce fournisseur.

## Écarts entre la politique et le code

La politique (`docs/privacy-policy.md` et `docs/index.html`) est mise à jour dans la même pull request : scan de photos, autorisation Camera, URL du serveur actuelle, fournisseurs FreeLLMAPI ou OpenRouter, et contact `contact@seinely.com`.

1. **Identifiant d'installation Sentry.** La politique décrit, lorsqu'un DSN est présent, la trace d'appels, la version de l'application, le modèle de l'appareil et la version d'Android. Elle dit qu'il n'y a pas d'identifiant de compte et que la collecte de données personnelles n'est pas activée. Le code n'active effectivement pas `dataCollection` ni `sendDefaultPii`. La documentation actuelle du SDK Android dit toutefois qu'un identifiant d'installation aléatoire part quand même. La politique ne le nomme pas. Payload non capturé.

2. **Images produit, chemin par défaut.** La politique dit qu'un appui sur Generate photo ou Refresh photo envoie le nom et la catégorie, et que le serveur les transmet à l'API d'images OpenRouter. Le client envoie bien ces deux champs à chaque appui. Le serveur ne transmet à OpenRouter que si `OPENROUTER_IMAGE_MODEL` est défini ; sinon il renvoie une erreur et n'appelle pas le fournisseur. La politique ne décrit pas ce cas « modèle non configuré ». Le bouton, lui, est dans l'interface.

3. **Quantité dans la liste de courses.** La politique dit que la liste stocke le nom, la quantité, l'état coché et la date d'ajout. La colonne `quantity` existe et vaut `"1"` par défaut. L'écran ne permet pas de saisir ni d'afficher une quantité : seulement le nom, la case et la suppression.

4. **Entraînement des modèles.** La politique dit qu'OpenRouter et le fournisseur traitent le message selon leurs conditions et peuvent le conserver. Elle ne dit pas que certains fournisseurs peuvent utiliser les inputs pour l'entraînement, ce que la politique OpenRouter du 31 août 2026 indique, et le code ne force pas un fournisseur qui s'y refuse.

Ce qui concorde désormais avec la politique mise à jour : trois emplacements Fridge / Freezer / Pantry ; date de péremption facultative et aussi envoyée avec la recette ; préférences non enregistrées dans l'inventaire ; notice de confidentialité à la première ouverture (et ancienne notice recettes) ; pas de compte ; pas de SDK publicitaire ; permissions Internet et Camera, sélecteur de photos système sans permission galerie large ; sauvegarde Android désactivée ; liste de courses non envoyée ; scan facultatif avec revue avant ajout ; URL de recettes, de scan et d'images en HTTPS.

## Point déjà à vérifier, et résultat

| Point | Résultat |
| --- | --- |
| Emplacements de stockage | Trois valeurs fixes : Fridge, Freezer, Pantry. Pas d'autre lieu. |
| Rien n'est envoyé avant une demande de recettes | Vrai pour le corps de la requête recettes : seul l'appui sur Generate recipes l'envoie, et le premier envoi attend Continue. Faux si on le lit comme « aucune donnée utilisateur ne quitte jamais l'appareil avant ça » : un scan envoie une photo vers `/api/scan`, Generate photo envoie le nom et la catégorie, et un build avec DSN Sentry peut envoyer un rapport de plantage, le tout sans demande de recettes. L'inventaire complet et la liste de courses ne sont pas téléversés tout seuls. |
| Conservation par le fournisseur d'IA | Pas éphémère. Durée non unique. Dépend du modèle routé. Le défaut du code est `openrouter/free`, sans drapeau de rétention nulle. OpenRouter dit ne pas stocker le contenu des prompts hors opt-in, métadonnées et cas CSAM, et transmettre au fournisseur, dont la conservation et l'éventuel entraînement sont les siens. Le compte OpenRouter de production n'a pas été lu. |
