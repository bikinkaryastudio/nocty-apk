# NOCTY R8 / ProGuard Configuration

-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# App data models & reflection-sensitive classes
-keep class com.example.** { *; }
-keep class com.nocty.** { *; }
-dontwarn com.nocty.**

# Kotlin Serialization (@Serializable)
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# Vanniktech Emoji iOS (preserve all iOS emoji providers, views, and drawable assets)
-keep class com.vanniktech.emoji.** { *; }
-dontwarn com.vanniktech.emoji.**

# Supabase Kotlin SDK & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**
-dontwarn org.slf4j.**

# OkHttp & Retrofit
-keepattributes Signature,Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# AndroidX Media3 (ExoPlayer & MediaSession)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Google ML Kit Subject Segmentation & Play Services
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# Room, Coil 3, Haze, Palette, Browser
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class coil3.** { *; }
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn coil3.**
-dontwarn dev.chrisbanes.haze.**
