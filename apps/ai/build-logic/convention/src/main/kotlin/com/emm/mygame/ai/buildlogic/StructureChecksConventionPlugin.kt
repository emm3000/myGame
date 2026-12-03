package com.emm.mygame.ai.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

class StructureChecksConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            tasks.register<CheckStructureTask>("checkStructure") {
                group = "verification"
                description = "Fails on a limit of StructureLimits.kt, and on a module the map and the settings " +
                    "do not both name."
                sourceFiles.setFrom(
                    fileTree(rootDir) {
                        include("**/*.kt")
                        exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**")
                    },
                )
                settingsFile.set(layout.projectDirectory.file("settings.gradle.kts"))
                mapFile.set(layout.projectDirectory.file("ARCHITECTURE.md"))
                serviceRoot.set(layout.projectDirectory)
                dependsOn(gradle.includedBuild("build-logic").task(":convention:test"))
            }
        }
    }
}
