import com.pswidersk.gradle.python.VenvTask

plugins {
    kotlin("jvm")
    application
    alias(libs.plugins.pythonPlugin)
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

pythonPlugin {
    pythonVersion = libs.versions.python.version.get()
    condaVersion = libs.versions.python.conda.get()
}

tasks {
    register<JavaExec>("runHeuristicWeightsRandomSearch") {
        group = "application"
        description = "Runs HeuristicWeightsRandomSearchKt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.HeuristicWeightsRandomSearchKt")
    }

    val pipInstall by registering(VenvTask::class) {
        group = "setup"
        description = "Installs required Python packages"

        venvExec = "pip"
        args = listOf(
            "install", "--isolated",
            "torch==${libs.versions.python.torch.get()}",
            "torchvision==${libs.versions.python.torchVision.get()}",
        )
    }

    register<VenvTask>("policyNetwork") {
        group = "application"
        description = "Runs policy_network.py"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "policy_network.py")
        dependsOn(pipInstall)
    }
}
