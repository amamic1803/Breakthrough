import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.version.get()))
        vendor.set(JvmVendorSpec.matching(libs.versions.java.vendor.get()))
    }

    android {
        namespace = "io.github.amamic1803.breakthrough.androidLibrary"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.version.get()))
        }
    }

	jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "io.github.amamic1803.breakthrough.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)

            packageName = "Breakthrough"
            description = "Breakthrough board game built with Compose Multiplatform"
            packageVersion = "1.0.0"

            macOS {
                bundleID = "io.github.amamic1803.breakthrough"
                iconFile.set(project.file("icons/icon.icns"))
            }
            windows {
                menuGroup = "Games"
                iconFile.set(project.file("icons/icon.ico"))
            }
            linux {
                menuGroup = "Games"
                iconFile.set(project.file("icons/icon.png"))
            }
        }
    }
}

// disable browser wasm test (there are no tests anyway,
// and it must have a browser installed to run, which might not always be the case in CI)
tasks.named("wasmJsBrowserTest") {
    enabled = false
}
