package com.jclopez.radiant.devtools.cli.presentation.components

import com.jclopez.radiant.devtools.cli.presentation.text.TextWriter
import com.jclopez.radiant.devtools.contract.scanner.Source

fun TextWriter.sourceBlock(source: Source, details: Boolean) {
    line("  Evento: ${source.eventName.ifBlank { "Sin nombre" }} (${source.eventId})")
    if (details) sourceDetails(source)
}

fun TextWriter.sourceDetails(source: Source) {
    line("  Detalles:")
    line("    Mapa: ${source.mapName.ifBlank { "Sin nombre" }} (${source.mapId})")
    line("    Coordenadas: ${source.x}, ${source.y}")
    line("    Página: ${source.pageIndex} · Índice de comando: ${source.commandIndex}")
    source.kind?.let { line("    Tipo: ${it.name.lowercase()}") }
    source.command?.takeIf { it.isNotBlank() }?.let { line("    Comando: $it") }
}
