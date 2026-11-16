plugins {
    id("com.android.application") version "9.5.1" apply false
    id("com.android.library") version "9.5.1" apply false
    // Put KGP on the buildscript classpath for AGP 9's built-in Kotlin support.
    // The Compose compiler plugin is applied in the app module.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}

tasks.register<Delete>("clean") {
    description = "clean"
    delete(rootProject.layout.buildDirectory)
}
