# Publier Garde-Manger sur Google Play

Le type `release` active R8 (minify) et la réduction des ressources. La signature n’est ajoutée que si le keystore d’upload est fourni par des variables d’environnement ou des propriétés Gradle. Ne commitez jamais le keystore, ses mots de passe, ni le base64.

## 1. Générer le keystore d’upload

Cette clé sert uniquement à signer les Android App Bundles envoyés à Play. Play App Signing garde la clé de signature de l’application et re-signe ce que les utilisateurs installent.

Sur une machine de confiance, avec un JDK installé (`keytool` est dans `bin`) :

```bash
keytool -genkeypair -v \
  -keystore fridgemind-upload.jks \
  -storetype PKCS12 \
  -alias fridgemind-upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

`keytool` demande le mot de passe du keystore et le nom distinctif. `CN=Garde-Manger, O=Garde-Manger, C=FR` suffit. Un keystore PKCS12 n’a qu’un mot de passe : `keytool` ignore un mot de passe de clé différent. Les secrets `FRIDGEMIND_KEYSTORE_PASSWORD` et `FRIDGEMIND_KEY_PASSWORD` doivent donc contenir ce même mot de passe. Conservez `fridgemind-upload.jks` et le mot de passe hors du dépôt : sans eux, les mises à jour Play signées avec cette clé d’upload ne pourront plus être publiées.

Exportez le certificat public, utile pour l’enregistrer dans la Play Console :

```bash
keytool -export -rfc \
  -alias fridgemind-upload \
  -file fridgemind-upload.pem \
  -keystore fridgemind-upload.jks
```

Encodez le fichier `.jks` en une seule ligne base64. C’est ce texte qui ira dans GitHub, pas le fichier lui-même.

```bash
# Linux
base64 -w 0 fridgemind-upload.jks

# macOS
base64 -i fridgemind-upload.jks | tr -d '\n'
```

```powershell
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("fridgemind-upload.jks"))
```

## 2. Secrets GitHub Actions

Dépôt → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.

| Secret | Contenu |
| --- | --- |
| `FRIDGEMIND_UPLOAD_KEYSTORE_BASE64` | keystore `.jks` encodé en base64 |
| `FRIDGEMIND_KEYSTORE_PASSWORD` | mot de passe du keystore |
| `FRIDGEMIND_KEY_ALIAS` | alias, par exemple `fridgemind-upload` |
| `FRIDGEMIND_KEY_PASSWORD` | mot de passe de la clé (le même que le keystore en PKCS12) |

Le job **Build signed release bundle** décode le secret, lance `bundleRelease`, et publie l’artefact `fridgemind-release-aab` : le `.aab` signé et le `mapping.txt` (à joindre dans la Play Console pour désobscurcir les plantages R8).

Si **aucun** de ces secrets n’est défini, le job ne signe pas et ne publie pas de bundle : il vérifie seulement que le release minifié compile, puis réussit. Le job debug continue de produire l’APK debug et de lancer les tests. Si seulement une partie des secrets est définie, le job échoue : la configuration est incomplète.

Le `versionCode` des builds CI est `github.run_number` (il augmente à chaque exécution du workflow). En local, sans `VERSION_CODE`, il reste `1`. Play refuse un bundle dont le `versionCode` n’est pas strictement supérieur au dernier déjà envoyé : publiez l’artefact CI, ou fixez `VERSION_CODE` au-dessus de la dernière version publiée.

Build local signé, sans rien écrire dans le dépôt. Variables d’environnement, ou les mêmes noms dans `~/.gradle/gradle.properties` :

```properties
FRIDGEMIND_KEYSTORE_PATH=/chemin/absolu/fridgemind-upload.jks
FRIDGEMIND_KEYSTORE_PASSWORD=…
FRIDGEMIND_KEY_ALIAS=fridgemind-upload
FRIDGEMIND_KEY_PASSWORD=…
VERSION_CODE=2
```

```bash
gradle bundleRelease
```

L’App Bundle signé est `app/build/outputs/bundle/release/app-release.aab`. Sans ces valeurs, `gradle assembleRelease` produit un APK release minifié mais non signé.

## 3. Activer Play App Signing

Play App Signing est obligatoire pour une nouvelle application.

1. Créez l’application dans la [Play Console](https://play.google.com/console) avec l’identifiant `com.gardemanger.app`.
2. Ouvrez **Tester et publier** → **Intégrité de l’application** (signature d’application Play).
3. Activez **Play App Signing**. Pour une app neuve, laissez Google générer et protéger la clé de signature de l’application. Vous ne la téléchargez pas et vous ne la mettez pas dans GitHub.
4. Enregistrez la clé d’upload : importez `fridgemind-upload.pem`, ou téléversez le premier `.aab` signé avec `fridgemind-upload.jks`. Play retient le certificat d’upload à partir de ce bundle.
5. Déposez `app-release.aab` sur une piste de test interne. Play vérifie la signature d’upload, puis re-signe l’application avec la clé Play App Signing avant de la proposer aux testeurs.
6. Pour la même version, téléversez le `mapping.txt` de l’artefact CI afin que les rapports d’erreurs soient lisibles.

N’envoyez pas le fichier `.jks` à Google. Seul le certificat public d’upload est enregistré. La clé privée reste dans le secret GitHub et dans votre copie hors ligne.
