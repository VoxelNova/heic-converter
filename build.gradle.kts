// Versions checked 2026-12-01:
// AGP 9.5.3 (Kotlin is built into AGP 9+, no kotlin-android plugin applied),
// Kotlin 2.4.21, Gradle 9.8.0, Compose BOM 2026.11.01 (needs compileSdk 37.1).
plugins {
    id("com.android.application") version "9.5.3" apply false
    // Pins the Kotlin version used by AGP's built-in Kotlin support.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
