package com.emm.mygame.ai.platform.infrastructure.commandline

internal class Flag(
    val name: String,
    val placeholder: String,
    val expected: String,
    val isWellFormed: (String) -> Boolean,
) {
    val usage: String
        get() = "$name $placeholder"
}

internal fun usageOf(flags: List<Flag>): String = flags.joinToString(" ", transform = Flag::usage)

internal fun textFlag(name: String, placeholder: String, expected: String): Flag =
    Flag(name, placeholder, expected, String::isNotBlank)

internal fun wholeNumberFlag(name: String, least: Long, most: Long): Flag =
    Flag(name, "<n>", "a whole number from $least to $most") { value: String ->
        value.toLongOrNull()?.let { number: Long -> number in least..most } == true
    }

internal fun finiteNumberFlag(name: String): Flag =
    Flag(name, "<x>", "a finite number") { value: String -> value.toDoubleOrNull()?.isFinite() == true }

internal fun choiceFlag(name: String, choices: Set<String>): Flag = Flag(
    name = name,
    placeholder = choices.joinToString("|", prefix = "<", postfix = ">"),
    expected = "${choices.toList().dropLast(1).joinToString(", ")} or ${choices.last()}",
    isWellFormed = { value: String -> value in choices },
)
