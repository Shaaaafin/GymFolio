# Keep kotlinx.serialization serializers used for Room drafts, assets, and backup JSON
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shafin.gymfolio.**$$serializer { *; }
-keepclassmembers class com.shafin.gymfolio.** {
    *** Companion;
}
-keepclasseswithmembers class com.shafin.gymfolio.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities & widget receiver
-keep class com.shafin.gymfolio.data.db.** { *; }
-keep class com.shafin.gymfolio.widget.GymFolioWidgetProvider { *; }
