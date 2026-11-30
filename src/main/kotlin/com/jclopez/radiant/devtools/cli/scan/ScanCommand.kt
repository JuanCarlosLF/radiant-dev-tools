package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.adapter.scan.UnsupportedScanSchemaException
import com.jclopez.radiant.devtools.application.scan.ScanResultsNotFound
import com.jclopez.radiant.devtools.application.scan.report.GetScanReport
import com.jclopez.radiant.devtools.contract.scanner.ScanStatus
import com.jclopez.radiant.devtools.cli.CliCommand
import com.jclopez.radiant.devtools.cli.arguments.ArgumentParser
import com.jclopez.radiant.devtools.cli.arguments.UsageException
import com.jclopez.radiant.devtools.cli.presentation.PrepareScanPresentation
import com.jclopez.radiant.devtools.cli.scan.presentation.ScanReportTextRenderer
import java.io.IOException
import java.io.PrintStream
import kotlinx.serialization.SerializationException

class ScanCommand(
    private val getScanReport: GetScanReport,
    private val stdout: PrintStream,
    private val stderr: PrintStream,
    private val preparePresentation: PrepareScanPresentation,
) : CliCommand {
    override val spec = ScanCommandSpec.command

    override suspend fun execute(args: List<String>): Int {
        val arguments = try {
            ArgumentParser.parse(spec, args)
        } catch (error: UsageException) {
            stderr.println("Usage error: ${error.message}")
            stderr.println("Usage: $usage")
            return 2
        }

        val report = try {
            getScanReport(arguments[ScanCommandSpec.map])
        } catch (error: ScanResultsNotFound) {
            stderr.println("No se ha encontrado el resultado del escaneo \"${error.path}\"")
            stderr.println()
            stderr.println("Asegúrate de que la raíz es \"radiant-devtools\" y \"artifacts\\scan-results.json\" existe.")
            stderr.println("Asegúrate de que has generado el artefacto mediante el scanner Ruby antes.")
            return 3
        } catch (error: IOException) {
            stderr.println("I/O error: ${error.message ?: "Unable to read scan results"}")
            return 3
        } catch (error: SerializationException) {
            stderr.println("Data error: ${error.message ?: "Invalid scan results JSON"}")
            return 1
        } catch (error: UnsupportedScanSchemaException) {
            stderr.println("Data error: ${error.message ?: "Unsupported scan results"}")
            return 1
        }

        val presentation = preparePresentation(report)
        stdout.println(ScanReportTextRenderer.render(
            presentation,
            details = arguments[ScanCommandSpec.details] ?: false,
        ))
        return if (report.status == ScanStatus.FAILED) 1 else 0
    }

}
