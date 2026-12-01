# Keep kotlinx.serialization classes for DataStore history persistence
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mobhealth.app.data.model.**$$serializer { *; }
-keepclassmembers class com.mobhealth.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.mobhealth.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
