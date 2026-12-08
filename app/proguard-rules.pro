# Download Zone Production R8 / ProGuard Rules

# Preserve ViewModel subclasses instantiated by AndroidX ViewModelProvider
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Preserve enums parsed via valueOf() in Room and DataStore
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Room database entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.local.** { *; }
-dontwarn androidx.room.paging.**

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Preserve line numbers for clean crash diagnostics without exposing local paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
