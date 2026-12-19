import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "com.notebookplush.shared"
        compileSdk = 37
        minSdk = 24
        androidResources.enable = true
        withHostTest {}
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material)
            implementation(libs.compose.ui)
            implementation(libs.navigationevent.compose)
            implementation(libs.compose.resources)
            implementation(libs.markdown.renderer)
            implementation(libs.markdown.renderer.m2)
            implementation(libs.coil.compose)
            implementation(libs.coil.svg)
            implementation(libs.coil.network.okhttp)
        }
        androidMain.dependencies {
            // Coil brings it along, but only to run with; recording an SVG calls it directly.
            implementation(libs.androidsvg)
        }
    }
}

compose.resources {
    packageOfResClass = "com.notebookplush.resources"
}
