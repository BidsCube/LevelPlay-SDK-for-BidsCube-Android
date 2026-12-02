plugins {
    id("com.android.application")
}

android {
    namespace = "com.bidscube.levelplay.r8check"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bidscube.levelplay.r8check"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.2.13"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }

    lint {
        abortOnError = true
        lintConfig = file("lint.xml")
    }
}

dependencies {
    implementation(project(":levelplay-adapter"))
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)
}
