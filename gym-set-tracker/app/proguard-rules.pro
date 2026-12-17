# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gymsettracker.app.data.local.**$$serializer { *; }
-keepclassmembers class com.gymsettracker.app.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class com.gymsettracker.app.data.local.** {
    kotlinx.serialization.KSerializer serializer(...);
}
