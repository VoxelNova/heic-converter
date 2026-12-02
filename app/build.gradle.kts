import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// versionCode grows automatically with every GitHub Actions run.
val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

// AdMob: Google test IDs are used until real IDs are written to gradle.properties.
// The test APK (debug) ALWAYS uses test IDs.
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
fun prop(name: String) = providers.gradleProperty(name).orNull?.trim().orEmpty()
val releaseAdmobAppId = prop("ADMOB_APP_ID").ifEmpty { testAdmobAppId }
val releaseInterstitialId = prop("ADMOB_INTERSTITIAL_ID").ifEmpty { testInterstitialId }

android {
    namespace = "com.voxelnova.heicconverter"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.voxelnova.heicconverter"
        // Android 10+: system HEIF decoder + MediaStore without storage permission.
        minSdk {
            version = release(29)
        }
        targetSdk {
            version = release(37)
        }
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }

    signingConfigs {
        // Permanent debug key kept in the repo, so test APKs install over each other.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            manifestPlaceholders["admobAppId"] = releaseAdmobAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$releaseAdmobAppId\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$releaseInterstitialId\"")
            // Release is signed in a separate CI step (jarsigner / apksigner).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$testAdmobAppId\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitialId\"")
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // ./gradlew testDebugUnitTest -PstoreShots=true renders Play Store screenshots
            all { test ->
                test.systemProperty("storeShots", providers.gradleProperty("storeShots").orNull ?: "false")
                test.systemProperty("storeShotsDir", layout.buildDirectory.dir("store-shots").get().asFile.absolutePath)
            }
        }
    }

    androidResources {
        // Language list for Android 13+ per-app language settings.
        generateLocaleConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    testImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    // AdMob: GMA Next-Gen SDK (Google's preferred Android SDK since July 2026) + GDPR consent (UMP)
    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    // Ads SDK pulls an old Fragment; ActivityResult APIs need Fragment 1.3+ (lint error otherwise).
    implementation("androidx.fragment:fragment-ktx:1.8.9")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
