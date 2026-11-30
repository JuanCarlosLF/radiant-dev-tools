package com.jclopez.radiant.devtools.cli.help

import com.jclopez.radiant.devtools.cli.arguments.CommandSpec

object HelpTextRenderer {
    fun render(commands: List<CommandSpec>): String = buildString {
        appendLine("Usage: <command> [options]")
        appendLine("--help: muestra esta ayuda global.")
        commands.forEach { command ->
            appendLine()
            appendLine(command.usage)
            appendLine("  ${command.description}")
            command.options.forEach { option ->
                appendLine("  ${option.syntax}")
                appendLine("    ${option.description}")
            }
            appendLine("  Combinaciones admitidas (opciones en cualquier orden, sin repetir):")
            command.examples().forEach { appendLine("    $it") }
        }
        appendLine()
        appendLine("Ejecuta desde la raíz de radiant-devtools.")
        appendLine("scan --help no está soportado; utiliza --help.")
    }.trimEnd()
}
