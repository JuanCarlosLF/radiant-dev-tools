package com.jclopez.radiant.devtools.cli.presentation.text

class TextWriter(val style: TextStyle) {
    private val output = StringBuilder()

    fun line(text: String = "") {
        wrap(text, style.width).forEach { output.appendLine(it) }
    }

    fun rule(character: Char = '─') = line(character.toString().repeat(style.width))

    fun box(lines: List<String>) {
        line("┌" + "─".repeat(style.width - 2) + "┐")
        lines.flatMap { wrap(it, style.width - 4) }.forEach {
            line("│ ${it.padEnd(style.width - 4)} │")
        }
        line("└" + "─".repeat(style.width - 2) + "┘")
    }

    override fun toString(): String = output.toString().trimEnd()

    private fun wrap(text: String, width: Int): List<String> = text.lines().flatMap { original ->
        val indent = original.takeWhile { it == ' ' }.take((width - 1).coerceAtLeast(0))
        val lines = mutableListOf<String>()
        var remaining = original
        while (remaining.length > width) {
            var cut = remaining.lastIndexOf(' ', width).takeIf { it > indent.length } ?: width
            if (remaining[cut - 1].isHighSurrogate()) cut--
            lines += remaining.take(cut).trimEnd()
            remaining = indent + remaining.drop(cut).trimStart()
        }
        lines + remaining
    }
}
