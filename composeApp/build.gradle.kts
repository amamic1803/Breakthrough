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
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jdk.version.get()))
        vendor.set(JvmVendorSpec.matching(libs.versions.jdk.vendor.get()))
    }

    android {
        namespace = libs.versions.app.id.get() + ".composeApp"
        compileSdk {
            version = release(libs.versions.android.sdk.get().toInt()) {
                minorApiLevel = libs.versions.android.sdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jdk.version.get()))
        }
        androidResources {
            enable = true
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
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.test) // in-memory settings for IDE previews
            implementation(libs.navigationevent.compose)
            implementation(projects.agents)
            implementation(projects.core)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }

        // add agents resources to the web target, so that they can be loaded by the app in the browser
        webMain {
            resources.srcDir(project(":agents").file("src/commonMain/resources"))
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "io.github.amamic1803.breakthrough.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)

            packageName = libs.versions.app.name.get()
            description = libs.versions.app.description.get()
            packageVersion = libs.versions.app.version.get()

            macOS {
                bundleID = libs.versions.app.id.get()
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
