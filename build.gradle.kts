plugins {
    id("com.android.application") version "8.9.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("com.android.library") version "8.9.1" apply false
}

// Repositories: see settings.gradle.kts (dependencyResolutionManagement).
// Ensure AndroidX without requiring gradle.properties in CI clones.
allprojects {
    if (findProperty("android.useAndroidX") == null) {
        extra["android.useAndroidX"] = true
    }
}

