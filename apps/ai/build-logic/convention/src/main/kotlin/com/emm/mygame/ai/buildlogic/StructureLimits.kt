package com.emm.mygame.ai.buildlogic

data class StructureLimits(
    val productionFileLines: Int,
    val testFileLines: Int,
    val productionFilesPerPackage: Int,
    val privateVarsPerFile: Int,
)

val serviceStructureLimits: StructureLimits = StructureLimits(
    productionFileLines = 250,
    testFileLines = 600,
    productionFilesPerPackage = 30,
    privateVarsPerFile = 5,
)
