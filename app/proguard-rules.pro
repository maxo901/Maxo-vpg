# MAXO VPN ProGuard / R8 Keep Rules

# Preserve WireGuard tunnel JNI and config APIs
-keep class com.wireguard.** { *; }
-dontwarn com.wireguard.**

# Preserve Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.example.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Preserve OkHttp & TLS classes
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature
-keepattributes *Annotation*

# Preserve KeystoreCrypto helper
-keep class com.example.security.KeystoreCrypto { *; }

# Keep WebView Chrome/Client callbacks
-keepclassmembers class * extends android.webkit.WebViewClient { public *; }
-keepclassmembers class * extends android.webkit.WebChromeClient { public *; }

# Line numbers for clearer crash reports
-keepattributes SourceFile,LineNumberTable
