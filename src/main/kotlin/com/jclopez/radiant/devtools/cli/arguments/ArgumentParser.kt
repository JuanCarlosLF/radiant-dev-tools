package com.jclopez.radiant.devtools.cli.arguments

class ParsedArguments internal constructor(private val values: Map<OptionSpec<*>, Any>) {
    @Suppress("UNCHECKED_CAST")
    operator fun <T : Any> get(option: OptionSpec<T>): T? = values[option] as T?
}

object ArgumentParser {
    fun parse(spec: CommandSpec, args: List<String>): ParsedArguments {
        val values = linkedMapOf<OptionSpec<*>, Any>()
        var index = 0
        while (index < args.size) {
            val token = args[index++]
            val option = spec.options.singleOrNull { it.name == token }
                ?: throw UsageException(spec.invalidUsageMessage)
            if (option in values) throw UsageException(spec.invalidUsageMessage)
            val raw = if (option.valueName != null) {
                args.getOrNull(index++) ?: throw UsageException(spec.invalidUsageMessage)
            } else null
            values[option] = option.parse(raw)
        }
        return ParsedArguments(values)
    }
}
