-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class software.henrik.template.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class software.henrik.template.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepattributes Signature, RuntimeVisibleAnnotations
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
