import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":libraries:platform"))
    implementation(project(":libraries:ads"))
    implementation(project(":libraries:localstorage"))
    implementation(project(":libraries:baseclass"))
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

// Release signing (upload key). Values come from app/androidApp/keystore.properties
// (gitignored, see keystore.properties.example) or RENTZY_* environment variables (CI).
// Without them, release builds are produced unsigned.
val keystoreProps = Properties().apply {
    val file = project.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key) ?: System.getenv(env)
val releaseStoreFile = signingValue("storeFile", "RENTZY_KEYSTORE_FILE")

// AdMob ids. Debug always uses Google's public sample ids (test ads only); release uses
// rentzy.admob.* from gradle.properties. A release build without real ids fails, so a
// test-ad build can't reach Play by accident; pass -Prentzy.admob.allowTestAds=true to
// build a release AAB with test ads anyway (e.g. to try signing before AdMob is set up).
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdmobBannerUnitId = "ca-app-pub-3940256099942544/9214589741"
val testAdmobInterstitialUnitId = "ca-app-pub-3940256099942544/1033173712"
val admobAppId = providers.gradleProperty("rentzy.admob.appId").orNull.orEmpty()
val admobBannerUnitId = providers.gradleProperty("rentzy.admob.bannerUnitId").orNull.orEmpty()
val admobInterstitialUnitId = providers.gradleProperty("rentzy.admob.interstitialUnitId").orNull.orEmpty()
val allowTestAds = providers.gradleProperty("rentzy.admob.allowTestAds").orNull == "true"
val hasRealAdmobIds = listOf(admobAppId, admobBannerUnitId, admobInterstitialUnitId).all { it.isNotBlank() }

android {
    namespace = "com.rentzy"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.muffinlabs.rentzy"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
        manifestPlaceholders["admobAppId"] = testAdmobAppId
        manifestPlaceholders["admobBannerUnitId"] = testAdmobBannerUnitId
        manifestPlaceholders["admobInterstitialUnitId"] = testAdmobInterstitialUnitId
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = project.file(releaseStoreFile)
                storePassword = signingValue("storePassword", "RENTZY_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "RENTZY_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "RENTZY_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (releaseStoreFile != null) signingConfig = signingConfigs.getByName("release")
            if (hasRealAdmobIds) {
                manifestPlaceholders["admobAppId"] = admobAppId
                manifestPlaceholders["admobBannerUnitId"] = admobBannerUnitId
                manifestPlaceholders["admobInterstitialUnitId"] = admobInterstitialUnitId
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        if (!hasRealAdmobIds && !allowTestAds) {
            throw GradleException(
                "Release build needs real AdMob ids: set rentzy.admob.appId, rentzy.admob.bannerUnitId and " +
                    "rentzy.admob.interstitialUnitId " +
                    "in gradle.properties (or pass -Prentzy.admob.allowTestAds=true to ship Google's test ads).",
            )
        }
    }
}
