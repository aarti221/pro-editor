plugins {
    id("org.jetbrains.kotlin.multiplatform") version "1.9.0" apply false
    id("com.android.application") apply false
    id("com.android.library") apply false
    id("org.jetbrains.kotlin.jvm") apply false
}

task clean(type: Delete) {
    delete rootProject.buildDir
}