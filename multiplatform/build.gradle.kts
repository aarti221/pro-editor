plugins {
    `org.jetbrains.kotlin.multiplatform`
}

kotlin {
    multiplatform {

        // Android source set
        android {
            namespace = "com.lighteditor.app"
            compileSdk = 37
            targetSdk = 33
            minSdk = 24

            defaultConfig {
                versionCode = 1
                versionName = "1.0"
            }
        }

        // JVM / Desktop source set (Linux, Windows, macOS)
        jvm {
            // Can run on Linux, Windows via JVM
            // For native, would use graalvm native-image plugin
        }

        sourceSets {
            commonMain.kotlin {
                // Common dependencies shared across all platforms
                dependencies {
                    // Core models
                    implementation("com.lighteditor:core-models:1.0")
                    // Filter manager
                    implementation("com.lighteditor:filter-manager:1.0")
                    // FFmpegKit common API
                    implementation("com.github.arthenica:ffmpeg-kit-full:7.5.0")
                }
            }

            androidMain.kotlin {
                dependencies {
                    // Android-specific dependencies
                    implementation("androidx.core:core-ktx:1.13.0")
                    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
                    implementation("androidx.activity:activity-ktx:1.8.0")
                    implementation("androidx.compose.ui:ui:1.6.7")
                    implementation("androidx.compose.material3:material3:1.2.0-rc01")
                    implementation("androidx.navigation:navigation-compose:2.8.0")
                    implementation("com.github.arthenica:ffmpeg-kit-full:7.5.0")
                    implementation("androidx.media3:media3-exoplayer:1.3.2")
                    implementation("androidx.media3:media3-transformer:1.3.2")
                    // Hilt for DI
                    implementation("com.google.dagger:hilt-android:2.48")
                    kapt("com.google.dagger:hilt-android-compiler:2.48")
                }
            }

            jvmMain.kotlin {
                dependencies {
                    // JVM common dependencies (shared with Linux/Windows)
                    implementation("org.jetbrains.kotlin:kotlin-stdlib")
                    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core-1.8.0")
                    implementation("com.github.arthenica:ffmpeg-kit-full:7.5.0")
                    implementation("androidx.media3:media3-exoplayer:1.3.2")
                    implementation("androidx.media3:media3-transformer:1.3.2")
                    // Swing for desktop UI (Linux/Windows)
                    implementation("javax.swing:swing:2.3")
                    implementation("java.awt:awt:2.3")
                }
            }
        }
    }
}