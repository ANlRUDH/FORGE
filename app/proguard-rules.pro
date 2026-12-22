-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.attan.forge.data.model.**$$serializer { *; }
-keepclassmembers class com.attan.forge.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.attan.forge.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.attan.forge.core.util.**$$serializer { *; }
-keepclassmembers class com.attan.forge.core.util.** {
    *** Companion;
}
-keepclasseswithmembers class com.attan.forge.core.util.** {
    kotlinx.serialization.KSerializer serializer(...);
}
