rootProject.name = "Rentzy"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// --- App ---
include(":app:androidApp")
include(":app:shared")

// --- Libraries ---
include(":libraries:baseclass")
include(":libraries:database")
include(":libraries:localstorage")
include(":libraries:platform")
include(":libraries:design")
include(":libraries:ktutil")
include(":libraries:ads")

// --- Features ---
include(":features:home:home-api")
include(":features:home:home-impl")
include(":features:property:property-api")
include(":features:property:property-impl")
include(":features:bills:bills-api")
include(":features:bills:bills-impl")
include(":features:finance:finance-impl")
include(":features:settings:settings-impl")
include(":features:tenants:tenants-impl")
