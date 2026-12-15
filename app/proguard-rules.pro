# Keep Kotlin metadata for reflection-based libraries (Moshi KotlinJsonAdapterFactory, Room, etc.)
-keep class kotlin.Metadata { *; }
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Moshi core, KotlinJsonAdapterFactory, and generated JsonAdapters
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * implements com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}
-dontwarn com.squareup.moshi.**

# Keep Room entities, DAOs, database, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Keep OkHttp & Okio
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

# Keep RiftWise data models, entities, remote DTOs, and enums
-keep class com.riftwise.app.data.model.** { *; }
-keep class com.riftwise.app.data.remote.** { *; }
-keep class com.riftwise.app.data.local.** { *; }
-keep class com.riftwise.app.data.ai.** { *; }
-keep class com.riftwise.app.domain.** { *; }
-keep class com.riftwise.app.core.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep org.json / manual JSON parsing stability
-keepnames class com.riftwise.app.ai.** { *; }
