plugins {
    base
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.graalvm.native) apply false
    alias(libs.plugins.spotless) apply false
}

val checkFilesPerPackage = tasks.register("checkFilesPerPackage") {
    group = "verification"
    description = "Fails when a production package holds more than 30 Java files (java-style.md, Structure limits)."
    val limit = 30
    val root = layout.projectDirectory.asFile
    val productionSources = fileTree(layout.projectDirectory) { include("*/src/main/java/**/*.java") }
    inputs.files(productionSources)
    doLast {
        val crowded = productionSources.files
            .groupBy { it.parentFile }
            .filterValues { it.size > limit }
            .map { (folder, files) -> "${folder.relativeTo(root)} holds ${files.size} files; the limit is $limit" }
        check(crowded.isEmpty()) { crowded.joinToString("\n") }
    }
}

tasks.check {
    dependsOn(checkFilesPerPackage)
}
