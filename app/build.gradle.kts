import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
    // REMOVED: secrets-gradle-plugin (no longer needed — no Google Maps API key)
}

// REMOVED: the duplicate android { manifestPlaceholders["MAPS_API_KEY"] } block that caused
// "android block declared twice" build error.

android {
    namespace = "com.tunifix.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tunifix.app"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val properties = Properties()
        val localPropertiesFile = project.rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }
        val geminiApiKey = properties.getProperty("gemini.api.key") ?: ""
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")

        vectorDrawables {
            useSupportLibrary = true
        }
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    // ── Firebase ─────────────────────────────
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.google.firebase:firebase-messaging-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")

    // ── OSMDroid (FREE map — no API key or billing needed) ──
    implementation("org.osmdroid:osmdroid-android:6.1.18")
    // REMOVED: play-services-maps, maps-compose (Google Maps → replaced by OSMDroid)

    // ── Location (still needed for GPS, no billing required) ──
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // ── CameraX ─────────────────────────────
    implementation("androidx.camera:camera-core:1.3.3")
    implementation("androidx.camera:camera-camera2:1.3.3")
    implementation("androidx.camera:camera-lifecycle:1.3.3")
    implementation("androidx.camera:camera-view:1.3.3")

    // ── WorkManager ─────────────────────────
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // ── Compose BOM ─────────────────────────
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // ── OSMDroid inside Compose via AndroidView ──
    implementation("androidx.compose.ui:ui-viewbinding")

    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // ── Lifecycle ───────────────────────────
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // ── Coroutines ──────────────────────────
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // ── Image loading ───────────────────────
    implementation("io.coil-kt:coil-compose:2.6.0")

    // ── ML Kit Image Labeling ───────────────
    implementation("com.google.mlkit:image-labeling:17.0.7")

    // ── Google Gemini API ────────────────────
    implementation("com.google.ai.client.generativeai:generativeai:0.7.0")

    // ── CSV ─────────────────────────────────
    implementation("com.opencsv:opencsv:5.9")

    // ── Core ────────────────────────────────
    implementation("androidx.core:core-ktx:1.13.1")

    // ── Testing ─────────────────────────────
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}