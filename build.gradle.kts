plugins {
    id("com.android.application") version "8.5.2" apply false
    id("com.android.library") version "8.5.2" apply false

    id("org.jetbrains.kotlin.android") version "2.0.21" apply false

    id("com.google.gms.google-services") version "4.4.2" apply false

    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") version "2.0.1" apply false

    // ✅ ADD THIS (REQUIRED FOR KOTLIN 2.0 + COMPOSE)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}