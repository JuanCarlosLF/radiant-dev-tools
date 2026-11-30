package com.jclopez.radiant.devtools.cli.scan.presentation

import com.jclopez.radiant.devtools.cli.presentation.ScanPresentation
import com.jclopez.radiant.devtools.cli.presentation.components.*
import com.jclopez.radiant.devtools.cli.presentation.text.TextStyle
import com.jclopez.radiant.devtools.cli.presentation.text.TextWriter
import com.jclopez.radiant.devtools.contract.scanner.Source
import com.jclopez.radiant.devtools.contract.scanner.Severity

object ScanReportTextRenderer {
    fun render(
        presentation: ScanPresentation,
        details: Boolean = false,
        style: TextStyle = TextStyle.terminal(),
    ): String {
        val report = presentation.report
        val writer = TextWriter(style)
        with(writer) {
            val soulSummary = when {
                report.mapId == null -> "Almas: ${report.soulCount}/108 eventos únicos · ${report.souls.size} apariciones"
                report.mapName == null && report.soulCount == 0 ->
                    "No se han detectado almas para el mapa ${report.mapId.value} en este escaneo."
                else -> "Hay ${report.soulCount} almas en ${report.mapName ?: ""} (${report.mapId.value})"
            }
            box(listOf(
                "SCAN REPORT",
                "Estado: ${report.status.name} · " + if (report.usable) "Utilizable" else "Resultado no utilizable",
                "Objetos: ${report.itemCount} hallazgos",
                soulSummary,
                "Estaciones de tutor: ${report.tutorStationCount}",
                "Diagnósticos: ${report.errorCount} errores · ${report.warningCount} avisos",
            ))
            // Visual map partitioning does not alter occurrences or application counts.
            val sources = buildList {
                addAll(report.items.map { it.source })
                addAll(report.souls.map { it.source })
                report.diagnostics.forEach {
                    it.source?.let(::add)
                    addAll(it.relatedSources)
                }
            }
            val maps = linkedMapOf<Int, String>()
            sources.forEach {
                if (maps[it.mapId].isNullOrBlank()) maps[it.mapId] = it.mapName
            }
            report.mapId?.let { maps.putIfAbsent(it.value, report.mapName ?: "") }
            for ((mapId, name) in maps) {
                line()
                rule('═')
                line("${name.ifBlank { "Sin nombre" }} | MapId: $mapId")
                rule('═')
                val items = report.items.filter { it.source.mapId == mapId }
                if (items.isNotEmpty()) {
                    line("ITEMS")
                    line("• ${items.size} hallazgos")
                    rule()
                    items.forEach { item ->
                        line()
                        line("${presentation.itemNames[item.itemId] ?: item.itemId} (x${item.quantity})" +
                            requirementLabel(item.requires, presentation.progression))
                        if (item.notes.isNotBlank()) line("Nota: ${item.notes}")
                        sourceBlock(item.source, false)
                        progressionBlock(item.stageId, presentation.progression)
                        if (details) {
                            sourceDetails(item.source)
                            line("    ItemId: ${item.itemId}")
                            if (item.requires.isNotEmpty()) line("    Requisitos: ${item.requires.joinToString(", ")}")
                            if (item.tags.isNotEmpty()) line("    Tags: ${item.tags.joinToString(", ")}")
                        }
                    }
                }
                val souls = report.souls.filter { it.source.mapId == mapId }
                if (souls.isNotEmpty()) {
                    line()
                    line("SOULS")
                    line("• ${souls.size} apariciones")
                    rule()
                    souls.forEach { soul ->
                        line()
                        line("Alma" + requirementLabel(soul.requires, presentation.progression))
                        if (soul.notes.isNotBlank()) line("Nota: ${soul.notes}")
                        sourceBlock(soul.source, false)
                        progressionBlock(soul.stageId, presentation.progression)
                        if (details) {
                            sourceDetails(soul.source)
                            if (soul.requires.isNotEmpty()) line("    Requisitos: ${soul.requires.joinToString(", ")}")
                        }
                    }
                }
                val diagnostics = report.diagnostics.filter { diagnostic ->
                    diagnostic.source?.mapId == mapId || diagnostic.relatedSources.any { it.mapId == mapId }
                }
                if (diagnostics.isNotEmpty()) {
                    line()
                    line("DIAGNOSTICS")
                    rule()
                    diagnostics.sortedBy { if (it.severity == Severity.ERROR) 0 else 1 }
                        .forEach { diagnosticBlock(it, details) }
                }
            }
            val unlocated = report.diagnostics.filter { it.source == null && it.relatedSources.isEmpty() }
            if (unlocated.isNotEmpty()) {
                line()
                line("DIAGNOSTICS · Sin mapa")
                rule()
                unlocated.forEach { diagnosticBlock(it, details) }
            }
            if (maps.isEmpty()) line("Sin hallazgos localizados.")
            if (report.diagnostics.isEmpty()) line("Diagnósticos: ninguno")
            if (presentation.warnings.isNotEmpty()) {
                line()
                line("AVISOS DE PRESENTACIÓN · No alteran el resultado del scanner")
                rule()
                presentation.warnings.forEach { line("• $it") }
            }
        }
        return writer.toString()
    }
}
