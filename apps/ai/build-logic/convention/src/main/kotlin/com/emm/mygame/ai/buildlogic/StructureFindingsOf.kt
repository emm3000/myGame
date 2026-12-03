package com.emm.mygame.ai.buildlogic

private val privateVar: Regex = Regex("""^\s+private var """, RegexOption.MULTILINE)

fun structureFindingsOf(sources: List<SourceFile>, limits: StructureLimits): List<String> {
    val production: List<SourceFile> = sources.filter(SourceFile::isProduction)
    return production.linesOver(limits.productionFileLines, "file-lines") +
        sources.filter(SourceFile::isTest).linesOver(limits.testFileLines, "test-lines") +
        production.packagesOver(limits.productionFilesPerPackage) +
        production.privateVarsOver(limits.privateVarsPerFile)
}

private fun List<SourceFile>.linesOver(limit: Int, check: String): List<String> =
    filter { it.lineCount > limit }.map { "$check ${it.path}: ${it.lineCount} lines, over $limit" }

private fun List<SourceFile>.packagesOver(limit: Int): List<String> =
    groupBy(SourceFile::directory)
        .filter { (_, files) -> files.size > limit }
        .map { (directory, files) -> "package-files $directory: ${files.size} production files, over $limit" }

private fun List<SourceFile>.privateVarsOver(limit: Int): List<String> =
    associateWith { privateVar.findAll(it.text).count() }
        .filter { (_, count) -> count > limit }
        .map { (file, count) -> "private-vars ${file.path}: $count private vars, over $limit" }
