pluginManagement {
    repositories {
        maven {
            name = "Fabric"
            url = uri("https://maven.fabricmc.net/")
        }
        // GitHub-hosted runners can get HTTP 429 from Maven Central while resolving the
        // Loom plugin classpath (e.g. kotlin-metadata-jvm). Try a Google-hosted mirror
        // first so a rate-limited Central request cannot fail plugin resolution.
        maven {
            name = "mavenCentralMirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "meteor-client"

// Loom's remap plugin supports both obfuscated (1.x) and unobfuscated (26.x) jars,
// but the no-remap mode has to be enabled before the plugin is applied.
val mcVersionForSettings = gradle.startParameter.projectProperties["minecraftVersion"]
    ?: providers.gradleProperty("minecraftVersion").orNull
    ?: "26.2"
val noRemap = !mcVersionForSettings.startsWith("1.")
gradle.projectsLoaded {
    rootProject.extra["fabric.loom.disableObfuscation"] = noRemap.toString()
}
