-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep class com.gymledger.app.domain.model.** { *; }
-dontwarn kotlinx.serialization.**
