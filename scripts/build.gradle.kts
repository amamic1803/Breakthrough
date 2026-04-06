plugins {
    kotlin("jvm")
    application
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jdk.version.get()))
        vendor.set(JvmVendorSpec.matching(libs.versions.jdk.vendor.get()))
    }
}

dependencies {
    implementation(projects.core)
    implementation(projects.agents)
}

application {
    mainClass.set("io.github.amamic1803.breakthrough.scripts.MainKt")
}
