// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Firebase Auth 25.x dikompilasi dengan Kotlin 2.4 (metadata 2.4.0), sedangkan
        // Kotlin bawaan AGP hanya 2.2.0. Menaikkan KGP ke 2.4.0 menyelesaikan "incompatible version of Kotlin".
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
}
