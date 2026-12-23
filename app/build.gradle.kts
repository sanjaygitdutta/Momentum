plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.momentum.fx"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.momentum.fx"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "1.0.11"

        ndk {
            // Real Android devices (ARM64 + ARMv7); omits ~56 MB of desktop emulator x86/x86_64 native libs
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            // Google Play 2027 DEX Optimization Compliance: full R8 shrinking, optimization & obfuscation
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Use debug signing only for local verification; replace with Play App Signing keystore before upload
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    androidResources {
        // Memory-map bundled MediaPipe & TFLite models instantaneously without decompression RAM overhead
        noCompress += listOf("task", "tflite", "lite")
    }

    packaging {
        jniLibs {
            // Compress .so native libs inside APK -> cuts APK size by >50% (~88 MB -> ~38 MB) and prevents OEM mmap/invalid-package errors!
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)

    // Media3 (ExoPlayer + Transformer + OpenGL Effects)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.ui)

    // On-Device Neural Vision (Offline 21-Keypoint MediaPipe Hands + ML Kit Person Cutout + Face/Eye Landmarks)
    implementation(libs.mlkit.segmentation.selfie)
    implementation(libs.mlkit.face.detection)
    implementation(libs.mediapipe.tasks.vision) {
        // Strip compile-time AutoValue annotation processor accidentally pulled in by MediaPipe POM
        exclude(group = "com.google.auto.value", module = "auto-value")
    }

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.ui.tooling)
}
