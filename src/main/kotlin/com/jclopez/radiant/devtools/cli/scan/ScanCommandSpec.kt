package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.application.scan.MapId
import com.jclopez.radiant.devtools.cli.arguments.CommandSpec
import com.jclopez.radiant.devtools.cli.arguments.OptionSpec
import com.jclopez.radiant.devtools.cli.arguments.UsageException

object ScanCommandSpec {
    val map = OptionSpec(
        name = "--map",
        valueName = "positive integer",
        exampleValue = "999",
        description = "Limita la consulta a un mapa. Su ID debe ser un entero positivo.",
        parse = { raw: String? ->
            val value = raw?.toIntOrNull()?.takeIf { it > 0 }
                ?: throw UsageException("map ID must be a positive integer")
            MapId(value)
        },
    )
    val details = OptionSpec(
        name = "--details",
        description = "Añade IDs, coordenadas, página y comando a cada hallazgo y diagnóstico.",
        parse = { _: String? -> true },
    )
    val command = CommandSpec(
        name = "scan",
        description = "Consulta el JSON ya publicado por el scanner Ruby; no ejecuta un escaneo.",
        options = listOf(map, details),
        // Preserve the established error text; generated usage below it explains details.
        invalidUsageMessage = "expected at most one '--map <positive integer>' option",
    )
}
