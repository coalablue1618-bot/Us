plugins {
    id("com.android.application") version "9.4.0" apply false
    // AGP 9.4 provides built-in Kotlin 2.2.10; the Compose compiler plugin must match it.
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}
