import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "com.rentzy.shared")
        }
    }

    android {
        namespace = "com.rentzy.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Features
            implementation(project(":features:home:home-impl"))
            implementation(project(":features:property:property-impl"))
            implementation(project(":features:bills:bills-impl"))
            implementation(project(":features:finance:finance-impl"))
            implementation(project(":features:settings:settings-impl"))
            implementation(project(":features:tenants:tenants-impl"))
            // Libraries
            implementation(project(":libraries:baseclass"))
            implementation(project(":libraries:database"))
            implementation(project(":libraries:localstorage"))
            implementation(project(":libraries:platform"))
            implementation(project(":libraries:design"))
            implementation(project(":libraries:ktutil"))
            implementation(project(":libraries:ads"))
            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            // Navigation
            implementation(libs.navigation.compose)
            // DI
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
        }
    }
}
