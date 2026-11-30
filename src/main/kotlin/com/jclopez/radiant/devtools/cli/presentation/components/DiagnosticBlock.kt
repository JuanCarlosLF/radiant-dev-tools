package com.jclopez.radiant.devtools.cli.presentation.components

import com.jclopez.radiant.devtools.application.scan.report.ScanReport
import com.jclopez.radiant.devtools.cli.presentation.text.TextWriter
import com.jclopez.radiant.devtools.contract.scanner.Severity

fun TextWriter.diagnosticBlock(diagnostic: ScanReport.Diagnostic, details: Boolean) {
    val label = if (diagnostic.severity == Severity.ERROR) "ERROR" else "AVISO"
    line("$label · [${diagnostic.code}]")
    line(diagnostic.message)
    diagnostic.source?.let { sourceBlock(it, details) }
    if (diagnostic.relatedSources.isNotEmpty()) {
        line("  Ubicaciones relacionadas: ${diagnostic.relatedSources.size}")
        diagnostic.relatedSources.forEach { sourceBlock(it, details) }
    } else if (diagnostic.source == null) {
        line("  Ubicación no disponible")
    }
    line()
}
