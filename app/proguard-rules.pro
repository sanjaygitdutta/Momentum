# =====================================================================
# Momentum FX — R8 Optimization & Shrinking Rules (Play 2027 Compliant)
# =====================================================================

# Keep line numbers & source file attributes for readable Play Console crash stacks
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep enum values() / valueOf() used by JSON draft persistence (ProjectStorageRepository)
-keepclassmembers enum com.momentum.fx.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep our custom Media3 GPU shader & Audio DSP hooks safely under R8 Full Mode
-keep class com.momentum.fx.engine.gl.MomentumGlEffect { *; }
-keep class com.momentum.fx.engine.audio.MomentumVoiceAudioProcessor { *; }

# Keep Jetpack Media3 & CameraX reflective factories safely
-keep class androidx.media3.effect.** { *; }
-keep class androidx.media3.transformer.** { *; }
-keep class androidx.camera.** { *; }

# Keep Google ML Kit, MediaPipe, Protobuf & AutoValue reflective/JNI classes safely under R8 Full Mode
-keep class com.google.mlkit.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
    <methods>;
}
-keep class com.google.protobuf.** { *; }
-keep class com.google.auto.value.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
-dontwarn com.google.android.gms.**
-dontwarn javax.lang.model.**
