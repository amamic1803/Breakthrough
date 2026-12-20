plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jdk.version.get()))
        vendor.set(JvmVendorSpec.matching(libs.versions.jdk.vendor.get()))
    }

    dependencies {
        implementation(projects.composeApp)
        implementation(libs.compose.uiToolingPreview)
        implementation(libs.androidx.activity.compose)
    }
}

android {
    namespace = libs.versions.app.id.get()
    compileSdk {
        version = release(libs.versions.android.sdk.get().toInt()) {
            minorApiLevel = libs.versions.android.sdkMinor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.sdk.get().toInt()
        applicationId = libs.versions.app.id.get()
        versionCode = libs.versions.app.versionCode.get().toInt()
        versionName = libs.versions.app.version.get()
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        create("release") {
            storeFile = file(providers.environmentVariable("SIGNING_KEYSTORE_PATH").orNull ?: ".")
            storePassword = providers.environmentVariable("SIGNING_KEYSTORE_PASSWORD").orNull ?: ""
            keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").orNull ?: ""
            keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").orNull ?: ""
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jdk.version.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jdk.version.get())
    }
}
