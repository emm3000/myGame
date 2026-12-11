package com.emm.mygame.ai.run.infrastructure

import java.nio.file.Files
import java.nio.file.Path

val recordRoot: Path = Path.of("apps", "ai", "runs")

fun isCheckoutRecordRoot(value: String): Boolean {
    if (value.isBlank()) return false
    val directory: Path = Path.of(value).toAbsolutePath().normalize()
    val checkout: Path = directory.parent?.parent?.parent ?: return false
    return directory == checkout.resolve(recordRoot) && Files.exists(checkout.resolve(".git"))
}

fun isFileInCheckoutRecordRoot(value: String): Boolean {
    if (value.isBlank()) return false
    val directory: Path = Path.of(value).toAbsolutePath().normalize().parent ?: return false
    return isCheckoutRecordRoot(directory.toString())
}
