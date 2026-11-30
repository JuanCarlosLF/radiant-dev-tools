package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.application.scan.MapId
import com.jclopez.radiant.devtools.application.scan.report.ScanReport
import com.jclopez.radiant.devtools.contract.scanner.ScanStatus
import com.jclopez.radiant.devtools.contract.scanner.Severity
import com.jclopez.radiant.devtools.contract.scanner.Source
import com.jclopez.radiant.devtools.contract.scanner.SourceKind
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import com.jclopez.radiant.devtools.cli.presentation.ScanPresentation
import com.jclopez.radiant.devtools.cli.presentation.text.TextStyle
import com.jclopez.radiant.devtools.cli.scan.presentation.ScanReportTextRenderer

class ScanReportTextRendererTest {

    private fun render(report: ScanReport): String =
        ScanReportTextRenderer.render(ScanPresentation(report), details = true, style = TextStyle(160))

    @Test
    fun `global summary uses the report soul count and shows informational total`() {
        val report = report(
            mapId = null,
            mapName = null,
            soulCount = 3,
            souls = listOf(soul(1), soul(2), soul(3), soul(4)),
        )

        val output = render(report)

        assertContains(output, "Almas: 3/108")
        assertFalse(output.contains("Almas: 4/108"))
        assertContains(output, "Diagnósticos: ninguno")
    }

    @Test
    fun `filtered summary uses only the map count`() {
        val output = render(
            report(
                mapId = 7,
                mapName = "Map Seven",
                soulCount = 3,
                souls = listOf(soul(1), soul(2), soul(3), soul(4)),
            )
        )

        assertContains(output, "Hay 3 almas en Map Seven (7)")
        assertFalse(output.contains("/108"))
    }

    @Test
    fun `filtered zero souls uses the known map name`() {
        val output = render(
            report(mapId = 7, mapName = "Map Seven", soulCount = 0, souls = emptyList())
        )

        assertContains(output, "Hay 0 almas en Map Seven (7)")
        assertFalse(output.contains("No se han detectado almas"))
    }

    @Test
    fun `filtered zero souls without a map name uses the exact fallback`() {
        val output = render(
            report(mapId = 999, mapName = null, soulCount = 0, souls = emptyList())
        )

        assertContains(output, "No se han detectado almas para el mapa 999 en este escaneo.")
        assertFalse(output.contains("/108"))
    }

    @Test
    fun `renders every soul occurrence with its prepared source details`() {
        val output = render(
            report(
                mapId = null,
                mapName = null,
                soulCount = 2,
                souls = listOf(
                    soul(1, pageIndex = 0, stageId = "stg_a1f3", requires = listOf("surf"), notes = "First note"),
                    soul(1, pageIndex = 1, stageId = "stg_b2e7", requires = listOf("cut"), notes = "Second note"),
                ),
            )
        )

        assertContains(output, "Tramo: stg_a1f3")
        assertContains(output, "Tramo: stg_b2e7")
        assertContains(output, "Requiere: surf")
        assertContains(output, "Requiere: cut")
        assertContains(output, "Nota: First note")
        assertContains(output, "Nota: Second note")
        assertContains(output, "Mapa: Map 1 (1)")
        assertContains(output, "Evento: Event 7 (7)")
        assertContains(output, "Página: 0")
        assertContains(output, "Página: 1")
        assertContains(output, "Índice de comando: 4")
        assertContains(output, "Coordenadas: 10, 11")
        assertContains(output, "Tipo: event")
        assertContains(output, "script_command")
    }

    @Test
    fun `renders nullable source metadata without crashing`() {
        val nullableSource = source(1).copy(kind = null, command = null)
        val output = render(
            report(
                mapId = null,
                mapName = null,
                soulCount = 1,
                souls = listOf(
                    ScanReport.Soul("stg_a1f3", emptyList(), "", nullableSource)
                ),
            )
        )

        assertFalse(output.contains("null"))
        assertFalse(output.contains("Tipo:"))
        assertContains(output, "Índice de comando: 4")
    }

    @Test
    fun `renders all duplicate related sources without source unknown`() {
        val sources = listOf(
            source(mapId = 1, eventId = 7, pageIndex = 0),
            source(mapId = 1, eventId = 7, pageIndex = 1),
            source(mapId = 1, eventId = 7, pageIndex = 2),
        )
        val output = render(
            report(
                mapId = null,
                mapName = null,
                soulCount = 1,
                souls = listOf(soul(1)),
                diagnostics = listOf(
                    ScanReport.Diagnostic(
                        code = "duplicate_soul_event",
                        severity = Severity.WARNING,
                        message = "Duplicate soul event",
                        source = null,
                        relatedSources = sources,
                    )
                ),
            )
        )

        assertContains(output, "[duplicate_soul_event]")
        sources.forEach { related ->
            assertContains(output, "Página: ${related.pageIndex}")
        }
        assertFalse(output.contains("source=unknown"))
    }

    @Test
    fun `preserves source-less and ordinary diagnostic source rendering`() {
        val output = render(
            report(
                mapId = null,
                mapName = null,
                soulCount = 0,
                souls = emptyList(),
                diagnostics = listOf(
                    ScanReport.Diagnostic(
                        code = "missing_source",
                        severity = Severity.WARNING,
                        message = "No source",
                        source = null,
                    ),
                    ScanReport.Diagnostic(
                        code = "scanner_warning",
                        severity = Severity.WARNING,
                        message = "Located warning",
                        source = source(mapId = 3, eventId = 9, pageIndex = 4),
                    ),
                ),
            )
        )

        assertContains(output, "[missing_source]")
        assertContains(output, "No source")
        assertContains(output, "Ubicación no disponible")
        assertContains(output, "[scanner_warning]")
        assertContains(output, "Located warning")
        assertContains(output, "Mapa: Map 3 (3)")
        assertContains(output, "Evento: Event 9 (9)")
        assertContains(output, "Página: 4")
        assertContains(output, "Índice de comando: 4")
        assertContains(output, "Coordenadas: 10, 11")
    }

    private fun report(
        mapId: Int?,
        mapName: String?,
        soulCount: Int,
        souls: List<ScanReport.Soul>,
        diagnostics: List<ScanReport.Diagnostic> = emptyList(),
    ) = ScanReport(
        status = ScanStatus.SUCCESS,
        usable = true,
        mapId = mapId?.let(::MapId),
        mapName = mapName,
        itemCount = 0,
        soulCount = soulCount,
        tutorStationCount = 0,
        warningCount = diagnostics.count { it.severity == Severity.WARNING },
        errorCount = diagnostics.count { it.severity == Severity.ERROR },
        items = emptyList(),
        souls = souls,
        diagnostics = diagnostics,
    )

    private fun soul(
        mapId: Int,
        eventId: Int = 7,
        pageIndex: Int = 0,
        stageId: String = "stg_a1f3",
        requires: List<String> = emptyList(),
        notes: String = "",
    ) = ScanReport.Soul(
        stageId = stageId,
        requires = requires,
        notes = notes,
        source = source(mapId, eventId, pageIndex),
    )

    private fun source(mapId: Int, eventId: Int = 7, pageIndex: Int = 0) = Source(
        kind = SourceKind.EVENT,
        command = "script_command",
        mapId = mapId,
        mapName = "Map $mapId",
        eventId = eventId,
        eventName = "Event $eventId",
        pageIndex = pageIndex,
        commandIndex = 4,
        x = 10,
        y = 11,
    )
}
