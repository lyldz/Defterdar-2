# Defterdar Android — R8 / ProGuard kuralları
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Data modelleri ve ViewModel'ler
-keep class com.example.defterdar.data.** { *; }
-keep class com.example.defterdar.ui.viewmodel.** { *; }
-keep class com.example.defterdar.update.** { *; }

# Coroutines & Kotlin Metadata
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlin.jvm.internal.**
