plugins {
    alias("com.android.application") version "8.5.0" apply false
    alias("com.android.library") version "8.5.0" apply false
    alias("org.jetbrains.kotlin.android") version "1.9.0" apply false
    alias("org.jetbrains.kotlin.jvm") version "1.9.0" apply false
}

task clean(type: Delete) {
    delete rootProject.buildDir
}