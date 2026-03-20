import org.gradle.plugins.signing.Sign

plugins {
    id("com.android.library")
    kotlin("android")
    id("maven-publish")
    id("signing")
}

android {
    namespace = "com.bidscube.sdk"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
}

dependencies {
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.ui)
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)
    implementation(libs.google.ump)
    implementation(libs.play.services.ads.identifier)
    implementation(libs.google.interactivemedia)
    implementation(libs.androidx.cardview)
    implementation(libs.google.material)
    implementation(libs.glide)
}

val sdkVersion by extra(System.getenv("BidscubeVersion") ?: "1.0.0")

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                groupId = "com.bidscube"
                artifactId = "bidscube-sdk"
                version = extra["sdkVersion"] as String
                from(components["release"])
                pom {
                    name.set("Bidscube Android SDK")
                    description.set("Bidscube core SDK for Android image, video, and native ads.")
                    url.set("https://github.com/BidsCube/LevelPlay-SDK-Android")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://github.com/BidsCube/LevelPlay-SDK-Android/blob/main/LICENSE")
                        }
                    }

                    developers {
                        developer {
                            id.set("bidscube-team")
                            name.set("Bidscube Team")
                            email.set("dev@bidscube.com")
                            organization.set("Bidscube")
                            organizationUrl.set("https://bidscube.com")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/BidsCube/LevelPlay-SDK-Android.git")
                        developerConnection.set("scm:git:ssh://github.com/BidsCube/LevelPlay-SDK-Android.git")
                        url.set("https://github.com/BidsCube/LevelPlay-SDK-Android")
                    }
                }
            }
        }

        repositories {
            maven {
                name = "central"
                url = uri("https://s01.oss.sonatype.org/service/local/staging/deploy/maven2/")
                credentials {
                    username = project.findProperty("mavenCentralUsername") as String? ?: ""
                    password = project.findProperty("mavenCentralPassword") as String? ?: ""
                }
            }
        }
    }
}

signing {
    useGpgCmd()
}

// GPG signing only when publishing to Maven Central (set BIDSCUBE_REQUIRE_SIGNING=true in CI).
tasks.withType<Sign>().configureEach {
    onlyIf { System.getenv("BIDSCUBE_REQUIRE_SIGNING")?.equals("true", ignoreCase = true) == true }
}

afterEvaluate {
    publishing.publications.findByName("release")?.let { signing.sign(it) }
    tasks.matching { it.name.startsWith("publish", ignoreCase = true) }.configureEach {
        dependsOn("assembleRelease")
    }
}
