package com.jclopez.radiant.devtools.cli.arguments

/** Optional, single-use named options; all declared options may be combined. */
class OptionSpec<T : Any>(
    val name: String,
    val description: String,
    val valueName: String? = null,
    val exampleValue: String? = null,
    val parse: (String?) -> T,
) {
    val syntax: String get() = name + (valueName?.let { " <$it>" } ?: "")
}

data class CommandSpec(
    val name: String,
    val description: String,
    val options: List<OptionSpec<*>>,
    val invalidUsageMessage: String = "invalid command arguments",
) {
    init {
        require(options.map { it.name }.distinct().size == options.size)
    }

    val usage: String get() = (listOf(name) + options.map { "[${it.syntax}]" }).joinToString(" ")

    /** Enumerate only combinations actually permitted by the parser. */
    fun examples(): List<String> = options.fold(listOf(name)) { forms, option ->
        forms + forms.map {
            "$it ${option.name}" + (option.valueName?.let { " ${option.exampleValue ?: "<$it>"}" } ?: "")
        }
    }
}

class UsageException(message: String) : IllegalArgumentException(message)
