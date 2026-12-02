# Billing Pro Admin ProGuard / R8 Rules
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep Firebase Realtime Database & Kotlinx Serialization models
-keep class com.billingpro.admin.models.** { *; }
-keep class com.billingpro.admin.data.local.entity.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.billingpro.admin.**$$serializer { *; }
-keepclassmembers class com.billingpro.admin.** {
    *** Companion;
}
-keepclasseswithmembers class com.billingpro.admin.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# R8 safety for release builds
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn java.lang.invoke.StringConcatFactory
