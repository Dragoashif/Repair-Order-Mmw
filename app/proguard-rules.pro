# R8 / ProGuard keep rules for Release and Benchmark builds

# Preserve annotations used by Firestore, Moshi, and R8 @Keep
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated classes and all members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore and Moshi model packages intact (fields, constructors, getters/setters)
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }

# Keep Firebase Firestore POJO annotations and Timestamp
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.PropertyName *;
}

# Keep Moshi generated adapters & Kotlin reflection metadata for KotlinJsonAdapterFactory
-keep class *JsonAdapter {
    public <init>(...);
}
-keepclassmembers class com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory { *; }
-keep class kotlin.Metadata { *; }

# Keep Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
