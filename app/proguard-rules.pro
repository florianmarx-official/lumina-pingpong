# Lumina PingPong – R8 / ProGuard

# Compose
-dontwarn androidx.compose.**
-keep class androidx.compose.runtime.** { *; }

# Kotlin / coroutines
-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Play Games Services v2
-keep class com.google.android.gms.games.** { *; }
-keep interface com.google.android.gms.games.** { *; }

# Google Sign-In / Auth
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.common.** { *; }

# Keep data classes used with Firestore maps
-keepclassmembers class com.example.pingpong.** {
    <init>(...);
    <fields>;
}

# Enums used in prefs / network
-keepclassmembers enum com.example.pingpong.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# OkHttp / gRPC internals sometimes pulled by Firebase
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
