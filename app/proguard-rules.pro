# kotlinx.serialization keeps generated serializers for the API DTO package.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class org.pianojockl.cccplayer.data.api.**$$serializer { *; }
-keepclassmembers class org.pianojockl.cccplayer.data.api.** {
    *** Companion;
}
-keepclasseswithmembers class org.pianojockl.cccplayer.data.api.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room and Media3 ship their own consumer rules. Keep OkHttp's platform hints.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
