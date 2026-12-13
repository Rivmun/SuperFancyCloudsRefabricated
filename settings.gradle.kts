pluginManagement {
    repositories {
        mavenLocal()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.kikugie.dev/snapshots")
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.architectury.dev/")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9-beta.1"
}

stonecutter {
    create(rootProject) {
        fun mc(version: String, vararg loaders: String) = loaders
            .forEach {
                if (sc.eval(version, ">=26.1")) {
                    version("$version-$it", version).buildscript = "build.$it-unobf.gradle.kts"
                } else {
                    version("$version-$it", version).buildscript = "build.$it.gradle.kts"
                }
            }

        mc("26.4", "fabric", "neoforge")
        mc("26.3", "fabric", "neoforge")
        mc("26.2", "fabric", "neoforge")
        mc("26.1",   "fabric", "neoforge")
        mc("1.21.11","fabric", "neoforge")

        vcsVersion = "26.4-fabric"
    }
}
