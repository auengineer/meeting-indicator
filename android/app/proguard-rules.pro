# kotlinx.serialization annotations and generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keep,includedescriptorclasses class com.anvil.meetingindicator.**$$serializer { *; }
-keepclassmembers class com.anvil.meetingindicator.** {
    *** Companion;
}
-keepclasseswithmembers class com.anvil.meetingindicator.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit: keep the type information OkHttp needs at runtime.
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
