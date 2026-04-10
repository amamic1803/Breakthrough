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
    implementation(libs.kotlinx.coroutinesCore)
}

application {
    mainClass.set("io.github.amamic1803.breakthrough.scripts.MainKt")
}

tasks.register<JavaExec>("runHeuristicWeightsRandomSearch") {
    group = "application"
    description = "Runs HeuristicWeightsRandomSearchKt"

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.amamic1803.breakthrough.scripts.HeuristicWeightsRandomSearchKt")
}
