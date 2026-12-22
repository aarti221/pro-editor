rootProject.name = "pro-editor"

# Multiplatform module
pluginManagement {
    repositories.google()
    mavenCentral()
}

dependencyResolutionManagement {
    repositories.setRoot(
        mavenCentral()
    )
}

include(":multiplatform")
include(":android-app")