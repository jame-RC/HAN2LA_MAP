# AMap
-keep class com.amap.api.** { *; }
-dontwarn com.amap.api.**
-keep class com.autonavi.** { *; }
-keep class com.loc.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
