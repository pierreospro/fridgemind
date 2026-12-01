import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Crash reporting stays off unless a DSN is injected at build time.
// Precedence: Gradle property (-PSENTRY_DSN or ~/.gradle/gradle.properties),
// then the SENTRY_DSN environment variable, then local.properties (gitignored).
// Do not put a real DSN in this file or in the committed gradle.properties.
fun readLocalProperty(name: String): String? {
    val file = rootProject.file("local.properties")
    if (!file.isFile) return null
    val properties = Properties()
    file.inputStream().use { properties.load(it) }
    return properties.getProperty(name)
}

fun javaStringLiteral(value: String): String = buildString {
    append('"')
    value.forEach { ch ->
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n', '\r' -> Unit
            else -> append(ch)
        }
    }
    append('"')
}

val sentryDsn: String = listOfNotNull(
    providers.gradleProperty("SENTRY_DSN").orNull,
    providers.environmentVariable("SENTRY_DSN").orNull,
    readLocalProperty("SENTRY_DSN")
).firstNotNullOfOrNull { it.trim().takeIf(String::isNotEmpty) }.orEmpty()

// Shared API token. Precedence: Gradle property, local.properties, then the environment.
// Do not commit FRIDGEMIND_APP_TOKEN. An empty value leaves the header off.
fun fridgeMindConfig(name: String): String? {
    val fromProject = (findProperty(name) as? String)?.trim()
    if (!fromProject.isNullOrBlank()) return fromProject
    val fromLocal = readLocalProperty(name)?.trim()
    if (!fromLocal.isNullOrBlank()) return fromLocal
    val fromEnv = System.getenv(name)?.trim()
    if (!fromEnv.isNullOrBlank()) return fromEnv
    return null
}

// Environment variables override Gradle properties (-P, ~/.gradle/gradle.properties).
// Never commit a keystore, password, or alias secret.
fun releaseSetting(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: (findProperty(name) as? String)?.takeIf { it.isNotBlank() }

fun expandUserPath(path: String): String =
    if (path.startsWith("~/")) System.getProperty("user.home") + path.removePrefix("~") else path

val keystorePath = releaseSetting("FRIDGEMIND_KEYSTORE_PATH")?.let(::expandUserPath)
val uploadStorePassword = releaseSetting("FRIDGEMIND_KEYSTORE_PASSWORD")
val uploadKeyAlias = releaseSetting("FRIDGEMIND_KEY_ALIAS")
val uploadKeyPassword = releaseSetting("FRIDGEMIND_KEY_PASSWORD")
val signingValues = listOf(keystorePath, uploadStorePassword, uploadKeyAlias, uploadKeyPassword)
val releaseSigningConfigured = signingValues.all { !it.isNullOrBlank() }

if (signingValues.any { !it.isNullOrBlank() } && !releaseSigningConfigured) {
    error(
        "Release signing is incomplete. Set all of FRIDGEMIND_KEYSTORE_PATH, " +
            "FRIDGEMIND_KEYSTORE_PASSWORD, FRIDGEMIND_KEY_ALIAS and FRIDGEMIND_KEY_PASSWORD, or none of them."
    )
}

val keystoreFile = keystorePath?.let { file(it) }
if (releaseSigningConfigured && (keystoreFile == null || !keystoreFile.isFile)) {
    error("Release keystore not found at $keystorePath")
}

val resolvedVersionCode = releaseSetting("VERSION_CODE")?.let { raw ->
    raw.toIntOrNull()?.takeIf { it > 0 }
        ?: error("VERSION_CODE must be a positive integer, got: $raw")
} ?: 1

android {
    namespace = "com.fridgemind.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fridgemind.app"
        minSdk = 26
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SENTRY_DSN", javaStringLiteral(sentryDsn))
        buildConfigField(
            "String",
            "FRIDGEMIND_APP_TOKEN",
            javaStringLiteral(fridgeMindConfig("FRIDGEMIND_APP_TOKEN").orEmpty())
        )
        // Release keeps this empty. Debug replaces it when a tester token is provided.
        buildConfigField("String", "FRIDGEMIND_TESTER_TOKEN", "\"\"")
        // API host for recipes and scanning. Override at build time to move backends.
        buildConfigField(
            "String",
            "FRIDGEMIND_AI_BASE_URL",
            javaStringLiteral(
                fridgeMindConfig("FRIDGEMIND_AI_BASE_URL")
                    ?: "https://fridgemind-api.34-155-135-153.sslip.io"
            )
        )
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = keystoreFile
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField(
                "String",
                "FRIDGEMIND_TESTER_TOKEN",
                javaStringLiteral(fridgeMindConfig("FRIDGEMIND_TESTER_TOKEN").orEmpty())
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

logger.lifecycle("Sentry crash reporting: ${if (sentryDsn.isEmpty()) "disabled (no DSN)" else "enabled"}")
logger.lifecycle(
    if (releaseSigningConfigured) {
        "FridgeMind: release signing configured (versionCode=$resolvedVersionCode)"
    } else {
        "FridgeMind: release signing not configured; release builds are unsigned (versionCode=$resolvedVersionCode)"
    }
)

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.room:room-runtime:2.8.2")
    implementation("androidx.room:room-ktx:2.8.2")
    ksp("androidx.room:room-compiler:2.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // Runtime SDK only. The Sentry Gradle plugin needs an auth token to upload
    // mappings, so it is not applied. Crash reporting still no-ops without a DSN.
    implementation("io.sentry:sentry-android:8.62.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("org.xerial:sqlite-jdbc:3.47.2.0")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.room:room-testing:2.8.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.10.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
