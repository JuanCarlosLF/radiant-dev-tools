package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.application.items.ItemNamesRepository
import com.jclopez.radiant.devtools.application.scan.ScanResultsRepository
import com.jclopez.radiant.devtools.application.scan.report.GetScanReport
import com.jclopez.radiant.devtools.cli.presentation.PrepareScanPresentation
import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import com.jclopez.radiant.devtools.cli.presentation.text.TextStyle
import com.jclopez.radiant.devtools.cli.scan.presentation.ScanReportTextRenderer
import com.jclopez.radiant.devtools.contract.scanner.*
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class ScanPresentationTest {
    @Test
    fun `normal and details retain each finding and attach details locally`() = runTest {
        val report = GetScanReport(repository())()
        var reads = 0
        val prepare = PrepareScanPresentation(object : ItemNamesRepository {
            override suspend fun loadNames(): Map<String, String> {
                reads++
                return mapOf("POTION" to "Poción")
            }
        }) { ProgressionNames(mapOf("s1" to "Tramo inicial"), mapOf("cut" to "Corte")) }
        val presentation = prepare(report)
        val normal = ScanReportTextRenderer.render(presentation)
        val detailed = ScanReportTextRenderer.render(presentation, details = true)
        assertEquals(1, reads)
        assertEquals(2, Regex("Poción \\(x2\\)").findAll(normal).count())
        assertContains(normal, "Poción (x2) · Requiere: Corte")
        assertContains(normal, "Evento: Recompensa (5)")
        assertContains(normal, "Tramo: Tramo inicial (s1)")
        assertContains(normal, "Almas: 1/108")
        assertFalse(normal.contains("Coordenadas"))
        assertFalse(normal.contains("Página:"))
        assertFalse(normal.contains("ItemId:"))
        assertFalse(normal.contains("requires=[]"))
        assertFalse(normal.contains("null"))
        assertEquals(2, Regex("ItemId: POTION").findAll(detailed).count())
        assertContains(detailed, "Página: 0")
        assertContains(detailed, "Página: 1")
        assertContains(detailed, "Coordenadas: 11, 2")
        assertContains(detailed, "Tags: hidden")
        assertContains(detailed, "[duplicate_soul_event]")
        assertTrue(detailed.indexOf("ItemId: POTION") < detailed.lastIndexOf("Poción (x2)"))
        assertEquals(2, report.items.size)
        assertEquals(listOf("cut"), report.items.first().requires)
        assertEquals("Nota original", report.items.first().notes)
        assertEquals(source(), report.items.first().source)
    }

    @Test
    fun `unavailable PBS falls back without changing scanner facts or requiring items for empty report`() = runTest {
        var reads = 0
        val prepare = PrepareScanPresentation(object : ItemNamesRepository {
            override suspend fun loadNames(): Map<String, String> {
                reads++
                throw IOException("missing PBS")
            }
        }) { ProgressionNames() }
        val report = GetScanReport(repository())()
        val presentation = prepare(report)
        assertSame(report, presentation.report)
        assertContains(ScanReportTextRenderer.render(presentation), "POTION (x2)")
        assertEquals(1, presentation.warnings.size)
        assertEquals(1, report.warningCount)
        prepare(report.copy(items = emptyList(), itemCount = 0))
        assertEquals(1, reads)
    }

    @Test
    fun `long values and boxed summary fit narrow text without losing content`() = runTest {
        val presentation = PrepareScanPresentation(object : ItemNamesRepository {
            override suspend fun loadNames() = mapOf("POTION" to "A".repeat(150))
        }) { ProgressionNames() }(GetScanReport(repository())())
        val output = ScanReportTextRenderer.render(presentation, true, TextStyle(width = 42))
        assertTrue(output.lines().all { it.length <= 42 }, output)
        assertTrue(output.lines().filter { it.startsWith("│") }.all { it.length == 42 })
        assertContains(output.replace("\n", "").replace(" ", ""), "A".repeat(150))
    }

    private fun repository() = object : ScanResultsRepository {
        override suspend fun getScanResults() = ScanResults(
            1, ScanStatus.FAILED,
            List(2) { ItemFinding("POTION", 2, "s1", listOf("cut"), source().copy(pageIndex = it), listOf("hidden"), "Nota original") },
            List(2) { SoulFinding("s1", emptyList(), source().copy(pageIndex = it), "") },
            emptyList(), emptyList(),
        )
    }

    private fun source() = Source(SourceKind.EVENT, null, 999, "Testingv", 5, "Recompensa", 0, 1, 11, 2)
}
