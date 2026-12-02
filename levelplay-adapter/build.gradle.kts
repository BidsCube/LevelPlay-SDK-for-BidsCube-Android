import org.gradle.plugins.signing.Sign

plugins {
    id("com.android.library")
    id("maven-publish")
    id("signing")
}

android {
    namespace = "com.ironsource.adapters.custom.bidscube"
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
    }
}

dependencies {
    implementation(libs.bidscube.sdk.full.video)
    implementation(libs.unity.mediation.sdk)
    implementation(libs.jetbrains.annotations)
    testImplementation(libs.junit)
}

val adapterVersion = libs.versions.levelplay.adapter.get()

afterEvaluate {
    val releaseComponent = components.findByName("release")
    if (releaseComponent != null) {
        publishing {
            publications {
                create<MavenPublication>("release") {
                    groupId = "com.bidscube"
                    artifactId = "levelplay-bidscube-adapter"
                    version = adapterVersion

                    from(releaseComponent)

                    pom {
                        name.set("LevelPlay Bidscube Adapter")
                        description.set("IronSource LevelPlay custom-network adapter for native Bidscube Android SDK.")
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
        }
    }
}

signing {
    useGpgCmd()
}

tasks.withType<Sign>().configureEach {
    onlyIf { System.getenv("BIDSCUBE_REQUIRE_SIGNING")?.equals("true", ignoreCase = true) == true }
}

afterEvaluate {
    publishing.publications.findByName("release")?.let { signing.sign(it) }
}
