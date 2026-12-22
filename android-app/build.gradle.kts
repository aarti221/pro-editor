plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
    id("com.google.devtools.build.android.lint.enable")
}

android {
    namespace = "com.lighteditor.app"
    compileSdk = 37
    targetSdk = 33

    defaultConfig {
        applicationId = "com.lighteditor.app"
        minSdk = 24
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        viewBinding true
    }

    compose {
        kotlinCompilerExtensionVersion = "1.5.0"
        platformBillOfMaterials = "org.jetbrains.compose:compose-bom:2024.07.00"
    }
}

dependencies {
    // AndroidX
    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.activity:activity-ktx:1.8.0")
    implementation("androidx.annotation:annotation:1.7.0")
    implementation("androidx.security:security-crypto:1.1.0")

    // Jetpack Compose UI
    implementation("androidx.compose.ui:ui:1.6.7")
    implementation("androidx.compose.ui:ui-graphics:1.6.7")
    implementation("androidx.compose.ui:ui-tooling:1.6.7")
    implementation("androidx.compose.material3:material3:1.2.0-rc01")
    implementation("androidx.compose.material:material:1.7.0")
    implementation("androidx.compose.ui:ui-unit:1.6.7")
    implementation("androidx.compose.ui:ui-framework:1.6.7")

    // Compose Navigation
    implementation("androidx.navigation:navigation-compose:2.8.0")

    // Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.0.0")

    // Media3 - Video editing core
    implementation("androidx.media3:media3-exoplayer:1.3.2")
    implementation("androidx.media3:media3-transformer:1.3.2")
    implementation("androidx.media3:media3-session:1.3.2")
    implementation("androidx.media3:media3-datasource-http:1.3.2")

    // FFmpegKit for advanced video operations
    implementation("com.github.arthenica:ffmpeg-kit-full:7.5.0")
    implementation("com.github.arthenica:ffmpeg-kit-gpu:7.5.0")

    // DataStore
    implementation("androidx.datastore:datastore:1.1.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coroutines and Flow
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.0")

    // Trivial networking (for future use)
    implementation("com.squareup.okio:okio:3.6.0")
}