# ── SatownTV R8 rules ────────────────────────────────────────────────────────
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Loại bỏ mọi android.util.Log call còn sót ở release (kể cả khi quên gate DEBUG)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# ── kotlinx.serialization ────────────────────────────────────────────────────
# Giữ serializer sinh tự động cho các DTO (Jellyfin/Jellyseerr models, cache)
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.satown.tv.**$$serializer { *; }
-keepclassmembers class io.satown.tv.** { *** Companion; }
-keepclasseswithmembers class io.satown.tv.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ── Retrofit / OkHttp / Okio ─────────────────────────────────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
# Giữ interface Retrofit (annotation-driven reflection)
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
