// Top-level build file
plugins {
    id("com.android.application") version "9.5.3" apply false
    // No org.jetbrains.kotlin.android here: AGP 9 compiles Kotlin
    // itself and rejects that plugin. Only the Compose compiler
    // plugin stays (TuxunQR-proven combo, CI run 47560254267).
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
}
