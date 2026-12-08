# Download Zone Production R8 / ProGuard Rules

# Preserve Room database entities and generated implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Preserve line numbers for clean crash diagnostics without leaking local file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
