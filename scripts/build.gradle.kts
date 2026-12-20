plugins {
    alias(libs.plugins.kotlinJvm)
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
    implementation(libs.kotlinx.coroutines.core)
}

application {
    mainClass.set("io.github.amamic1803.breakthrough.scripts.MainKt")
}

tasks {
    register<JavaExec>("runMainKt") {
        group = "application"
        description = "Runs MainKt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.MainKt")
    }

    register<JavaExec>("runHeuristicWeightsGridSearch") {
        group = "application"
        description = "Runs HeuristicWeightsGridSearchKt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.HeuristicWeightsGridSearchKt")
    }

    register<JavaExec>("runHeuristicWeightsRandomSearch") {
        group = "application"
        description = "Runs HeuristicWeightsRandomSearchKt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.HeuristicWeightsRandomSearchKt")
    }

    register<JavaExec>("runTestVSrandom") {
        group = "application"
        description = "Runs TestVSrandomKt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.TestVSrandomKt")
    }
}
