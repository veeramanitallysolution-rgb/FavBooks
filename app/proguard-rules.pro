# Keep Firestore data model classes for reflection-based toObject() deserialization
-keep class com.example.data.model.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Preserve annotations used by Firebase & Kotlin serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Prevent R8 warnings for transitive PDFBox / BouncyCastle desktop AWT references
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**
-dontwarn org.bouncycastle.**
