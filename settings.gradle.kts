rootProject.name = "Quran"

// Typed accessors: projects.shared instead of project(":shared")
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        // Google's repository serves only its own groups. Restricting it keeps
        // lookups fast and stops look-alike artifacts from being resolved there.
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download a JDK it needs but cannot find: Compose Hot Reload runs the desktop app on
    // a JetBrains Runtime and asks for it as a toolchain. Downloads land in ~/.gradle/jdks.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// iosApp is an Xcode project, not a Gradle module: Xcode calls Gradle to build the shared framework.
include(":shared")
include(":androidApp")
include(":desktopApp")
