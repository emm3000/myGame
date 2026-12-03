package com.emm.mygame.ai.buildlogic

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

abstract class CheckStructureTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val settingsFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mapFile: RegularFileProperty

    @get:Internal
    abstract val serviceRoot: DirectoryProperty

    @TaskAction
    fun check() {
        val root: File = serviceRoot.get().asFile
        val sources: List<SourceFile> = sourceFiles.files.map { file ->
            SourceFile(file.relativeTo(root).invariantSeparatorsPath, file.readText())
        }
        val findings: List<String> = structureFindingsOf(sources, serviceStructureLimits) +
            mapFindingsOf(settingsFile.get().asFile.readText(), mapFile.get().asFile.readText())
        check(findings.isEmpty()) {
            findings.joinToString(separator = "\n", prefix = STRUCTURE_VIOLATIONS)
        }
    }
}

private const val STRUCTURE_VIOLATIONS: String =
    "Structure violations (the limits of ADR 056, section 6, and the module table of apps/ai/ARCHITECTURE.md):\n"
