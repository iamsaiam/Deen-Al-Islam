# ProGuard rules for Deen Al Islam

# AdMob / Play Services
-keep public class com.google.android.gms.ads.** { *; }
-keep public class com.google.ads.** { *; }

# Meta Audience Network
-keep class com.facebook.ads.** { *; }
-dontwarn com.facebook.ads.**

# Lottie
-keep class com.airbnb.lottie.** { *; }

# Gson / JSON
-keep class com.google.gson.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Room
-keep class androidx.room.paging.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# Support Library / AndroidX
-keep class androidx.appcompat.** { *; }
-keep interface androidx.appcompat.** { *; }
-keep class androidx.core.** { *; }
-keep interface androidx.core.** { *; }

# Keep data models
-keep class com.aroet.deenalislam.api.** { *; }
-keep class com.aroet.deenalislam.database.** { *; }

# General
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
