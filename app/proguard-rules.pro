# Keep Compose, Kotlin Serialization, and SQLite models intact
-keepattributes *Annotation*,InnerClasses,Signature
-dontwarn kotlinx.serialization.**
-keepclassmembers class **$serializer { *; }
-keepclassmembers class com.example.bptracker.** { *; }
