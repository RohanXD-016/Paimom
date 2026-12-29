# Keep kotlinx.serialization generated classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dartotsu.app.**$$serializer { *; }
-keepclassmembers class com.dartotsu.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.dartotsu.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
