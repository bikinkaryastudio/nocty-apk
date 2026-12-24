# ==============================================================================
# NOCTY Audio — Comprehensive R8 / ProGuard Configuration
# Prevents runtime obfuscation / reflection crashes across release builds.
# ==============================================================================

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeInvisibleAnnotations, AnnotationDefault, Exceptions

# Kyant0 Android Liquid Glass backdrop and RuntimeShader classes
-keep class io.github.kyant0.** { *; }
-dontwarn io.github.kyant0.**

# Keep Parcelables & Native JNI bridges
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# ==============================================================================
# 1. App Data Models, Enums & Reflection-Sensitive Classes
# ==============================================================================
-keep class com.example.** { *; }
-keepclassmembers class com.example.** { *; }
-keep class com.nocty.** { *; }
-dontwarn com.nocty.**

# Preserve enum values()/valueOf() for serialization & Room converters
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ==============================================================================
# 2. Kotlinx Serialization, Gson & JSON Models
# ==============================================================================
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    @kotlinx.serialization.SerialName <fields>;
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep @kotlinx.serialization.Serializable class * { *; }
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**
-dontwarn com.google.gson.**

# ==============================================================================
# 3. Supabase Kotlin SDK (Auth, Postgrest, Storage, Realtime, Serializers)
# ==============================================================================
-keep class io.github.jan.supabase.** { *; }
-keepclassmembers class io.github.jan.supabase.** { *; }
-keep class io.github.jan.supabase.gotrue.** { *; }
-keep class io.github.jan.supabase.auth.** { *; }
-keep class io.github.jan.supabase.postgrest.** { *; }
-keep class io.github.jan.supabase.storage.** { *; }
-keep class io.github.jan.supabase.realtime.** { *; }
-keep class io.github.jan.supabase.serializer.** { *; }
-dontwarn io.github.jan.supabase.**

# ==============================================================================
# 4. Ktor Client Engine, ContentNegotiation & ServiceLoaders
# ==============================================================================
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }
-keep class * implements io.ktor.client.HttpClientEngineFactory { *; }
-keep class * implements io.ktor.client.plugins.HttpClientPlugin { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
-dontwarn java.lang.management.**

# ==============================================================================
# 5. AndroidX Media3 (ExoPlayer, MediaSession, DataSources & Cache)
# ==============================================================================
-keep class androidx.media3.** { *; }
-keepclassmembers class androidx.media3.** { *; }
-keep class * extends androidx.media3.session.MediaLibraryService
-keep class * extends androidx.media3.session.MediaSessionService
-keep class * implements androidx.media3.datasource.DataSource$Factory { *; }
-dontwarn androidx.media3.**

# ==============================================================================
# 6. Google ML Kit Subject Segmentation & Play Services
# ==============================================================================
-keep class com.google.mlkit.vision.segmentation.** { *; }
-keep class com.google.mlkit.** { *; }
-keepclassmembers class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-keepclassmembers class com.google.android.gms.** { *; }
-keep class com.google.android.odml.** { *; }
-keep class com.google.photos.vision.barhopper.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.odml.**

# ==============================================================================
# 7. Vanniktech Emoji iOS (Providers, Categories, Drawable Assets & Views)
# ==============================================================================
-keep class com.vanniktech.emoji.** { *; }
-keepclassmembers class com.vanniktech.emoji.** { *; }
-keep class * implements com.vanniktech.emoji.EmojiProvider { *; }
-keep class * extends com.vanniktech.emoji.EmojiAndroidProvider { *; }
-dontwarn com.vanniktech.emoji.**

# ==============================================================================
# 8. OkHttp, Retrofit, Coroutines, Room, Coil 3, Haze & Palette
# ==============================================================================
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class retrofit2.** { *; }
-keepclassmembers class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class coil3.** { *; }
-keep class dev.chrisbanes.haze.** { *; }
-keep class androidx.palette.** { *; }
-dontwarn coil3.**
-dontwarn dev.chrisbanes.haze.**
