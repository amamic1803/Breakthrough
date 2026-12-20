import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jdk.version.get()))
        vendor.set(JvmVendorSpec.matching(libs.versions.jdk.vendor.get()))
    }

    android {
        namespace = "${libs.versions.app.id.get()}.agents"
        compileSdk {
            version = release(libs.versions.android.sdk.get().toInt()) {
                minorApiLevel = libs.versions.android.sdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jdk.version.get()))
        }
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.onnxruntime.android)
        }
        jvmMain.dependencies {
            implementation(libs.onnxruntime)
        }
        webMain.dependencies {
            npm("onnxruntime-web", libs.versions.onnxruntime.get())
            implementation(libs.kotlinx.browser)
        }
    }
}

// disable browser wasm test (there are no tests anyway,
// and it must have a browser installed to run, which might not always be the case in CI)
tasks.named("wasmJsBrowserTest") {
    enabled = false
}
