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
        missingDimensionStrategy("videoMode", "fullVideo")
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
    implementation(project(":sdk"))
    implementation(libs.unity.mediation.sdk)
    implementation(libs.jetbrains.annotations)
}

val adapterVersion = System.getenv("BidscubeLevelPlayAdapterVersion") ?: "1.1.0"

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

                        withXml {
                            val root = asNode() as groovy.util.Node
                            val dependencies = root.get("dependencies") as? groovy.util.NodeList ?: return@withXml
                            if (dependencies.isEmpty()) {
                                return@withXml
                            }
                            val depParent = dependencies[0] as groovy.util.Node
                            for (child in depParent.children()) {
                                val dep = child as? groovy.util.Node ?: continue
                                val groupList = dep.get("groupId") as groovy.util.NodeList
                                val artifactList = dep.get("artifactId") as groovy.util.NodeList
                                if (groupList.isEmpty() || artifactList.isEmpty()) {
                                    continue
                                }
                                val group = (groupList[0] as groovy.util.Node).text()
                                val artifact = (artifactList[0] as groovy.util.Node).text()
                                if (group == "com.bidscube" && (artifact == "sdk" || artifact == "bidscube-sdk")) {
                                    (artifactList[0] as groovy.util.Node).setValue("bidscube-sdk-full-video")
                                }
                            }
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
