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
    implementation(libs.kotlinx.coroutines.core)
}

application {
    mainClass.set("io.github.amamic1803.breakthrough.scripts.MainKt")
}

pythonPlugin {
    pythonVersion = libs.versions.python.version.get()
    condaVersion = libs.versions.python.conda.get()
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

        register<JavaExec>("runHeuristicWeightsGridSearch2") {
        group = "application"
        description = "Runs HeuristicWeightsGridSearch2Kt"

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("io.github.amamic1803.breakthrough.scripts.HeuristicWeightsGridSearch2Kt")
    }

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
            "torchvision==${libs.versions.python.torchvision.get()}",
            "onnx==${libs.versions.python.onnx.get()}",
            "onnxscript==${libs.versions.python.onnxscript.get()}",
        )
    }

    register<VenvTask>("policyNetworkTrain") {
        group = "application"
        description = "Runs policy_network.py train"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "policy_network.py", "train")
        dependsOn(pipInstall)
    }

    register<VenvTask>("policyNetworkExport") {
        group = "application"
        description = "Runs policy_network.py export"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "policy_network.py", "export")
        environment = mapOf("PYTHONIOENCODING" to "utf-8")
        dependsOn(pipInstall)
    }

    register<VenvTask>("valueNetworkTrain") {
        group = "application"
        description = "Runs value_network.py train"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "value_network.py", "train")
        dependsOn(pipInstall)
    }

    register<VenvTask>("valueNetworkExport") {
        group = "application"
        description = "Runs value_network.py export"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "value_network.py", "export")
        environment = mapOf("PYTHONIOENCODING" to "utf-8")
        dependsOn(pipInstall)
    }

    register<VenvTask>("alphaZeroTrain") {
        group = "application"
        description = "Runs alpha_zero.py train"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "alpha_zero.py", "train")
        dependsOn(pipInstall)
    }

    register<VenvTask>("alphaZeroExport") {
        group = "application"
        description = "Runs alpha_zero.py export"

        workingDir = projectDir.resolve("src/main/python")
        args = listOf("-u", "alpha_zero.py", "export")
        environment = mapOf("PYTHONIOENCODING" to "utf-8")
        dependsOn(pipInstall)
    }
}
