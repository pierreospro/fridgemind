# FridgeMind release keep rules.
# R8 full mode is on for the release build type. These rules keep the
# reflection and platform surfaces the minified app still calls:
# Room, JSON parsing (org.json and kotlinx.serialization), and HTTP.

# Annotations and generic signatures used by Room, Kotlin metadata,
# and JSON serializers.
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# --- Room -----------------------------------------------------------------
# Room's generated _Impl classes call entity constructors and read fields.
# Migrations are anonymous subclasses whose SQL must survive shrinking.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
    @androidx.room.* <fields>;
}
-keep class com.fridgemind.app.data.FridgeDatabase { *; }
-keep class com.fridgemind.app.data.FridgeDatabase_Impl { *; }
-keep class com.fridgemind.app.data.FoodItem { *; }
-keep class com.fridgemind.app.data.ShoppingItem { *; }
-keep class com.fridgemind.app.data.RecipeFavorite { *; }
-keep class com.fridgemind.app.data.FoodItemDao { *; }
-keep class com.fridgemind.app.data.ShoppingItemDao { *; }
-keep class com.fridgemind.app.data.RecipeFavoriteDao { *; }
-keep class com.fridgemind.app.data.**_Impl { *; }
-dontwarn androidx.room.paging.**

# --- JSON parsing (org.json) ----------------------------------------------
# Recipe and product-image calls build and read org.json.JSONObject /
# JSONArray. The classes ship in android.jar; keep them if a bundled
# copy is ever on the classpath, and do not fail the build if not.
-keep class org.json.** { *; }
-dontwarn org.json.**

# --- Kotlin serialization -------------------------------------------------
# Official consumer rules from kotlinx.serialization. They no-op until a
# @Serializable model is added, and they keep generated $$serializer
# classes if the compiler emits them. -dontwarn covers a classpath that
# does not include the runtime yet.
-dontwarn kotlinx.serialization.**
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** Companion;
}
-keepclasseswithmembers class <2> {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.fridgemind.app.**$$serializer { *; }
-keepclassmembers class com.fridgemind.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.fridgemind.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Networking -----------------------------------------------------------
# Recipes and product images use java.net.HttpURLConnection over HTTPS.
# Platform sockets are not in the APK. dontwarn keeps R8 from failing if
# an optional TLS or HTTP stack (OkHttp, Retrofit, Conscrypt) is absent.
-dontwarn java.net.**
-dontwarn javax.net.ssl.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keep class com.fridgemind.app.MainActivity { *; }
