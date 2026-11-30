package com.jclopez.radiant.devtools.cli.presentation

import com.jclopez.radiant.devtools.application.items.ItemNamesRepository
import com.jclopez.radiant.devtools.application.scan.report.ScanReport
import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import java.io.IOException

data class ScanPresentation(
    val report: ScanReport,
    val itemNames: Map<String, String> = emptyMap(),
    val progression: ProgressionNames = ProgressionNames(),
    val warnings: List<String> = emptyList(),
)

/** Enrich display data only; never alter scanner facts or persist enriched names. */
class PrepareScanPresentation(
    private val items: ItemNamesRepository,
    private val loadProgression: suspend () -> ProgressionNames,
) {
    suspend operator fun invoke(report: ScanReport): ScanPresentation {
        val warnings = mutableListOf<String>()
        suspend fun <T> readNames(label: String, read: suspend () -> T): T? = try {
            read()
        } catch (error: IOException) {
            warnings += "$label no disponible: ${error.message}. Se muestran IDs."
            null
        } catch (error: IllegalArgumentException) {
            warnings += "$label inválido: ${error.message}. Se muestran IDs."
            null
        }
        val names = if (report.items.isEmpty()) emptyMap() else {
            val result = readNames("PBS/items.txt") { items.loadNames() }
            if (result != null) {
                report.items.map { it.itemId }.distinct().filter { it !in result }.forEach {
                    warnings += "PBS/items.txt no contiene nombre para $it. Se muestra el ID."
                }
            }
            result ?: emptyMap()
        }
        val progression = if (report.items.isEmpty() && report.souls.isEmpty()) ProgressionNames() else {
            readNames("Catálogo de progresión") { loadProgression() } ?: ProgressionNames()
        }
        return ScanPresentation(report, names, progression, warnings)
    }
}
