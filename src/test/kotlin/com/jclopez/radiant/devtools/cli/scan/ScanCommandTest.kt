package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.adapter.scan.JsonScanResultsRepository
import com.jclopez.radiant.devtools.adapter.scan.ScanResultReader
import com.jclopez.radiant.devtools.application.scan.ScanResultsRepository
import com.jclopez.radiant.devtools.application.scan.report.GetScanReport
import com.jclopez.radiant.devtools.contract.scanner.ScanResults
import com.jclopez.radiant.devtools.application.items.ItemNamesRepository
import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import com.jclopez.radiant.devtools.cli.presentation.PrepareScanPresentation
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.PrintStream
import java.nio.file.Path
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteIfExists
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertContains
import kotlin.test.assertTrue
import com.jclopez.radiant.devtools.contract.scanner.ScanStatus
import com.jclopez.radiant.devtools.cli.CliApplication
import kotlinx.serialization.SerializationException
import com.jclopez.radiant.devtools.adapter.scan.UnsupportedScanSchemaException

class ScanCommandTest {

    private val tempFiles = mutableListOf<Path>()

    @AfterTest
    fun cleanTempFiles() {
        tempFiles.forEach { it.deleteIfExists() }
        tempFiles.clear()
    }

    @Test
    fun `renders actionable missing results guidance on stderr only`() = runTest {
        // GIVEN
        val path = createTempFile("missing-scan", ".json")
        tempFiles.add(path)
        path.deleteIfExists()
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()
        val command = ScanCommand(
            GetScanReport(JsonScanResultsRepository(ScanResultReader(), path)),
            PrintStream(stdout),
            PrintStream(stderr),
            presentation(),
        )

        // WHEN
        val exitCode = command.execute(emptyList())

        // THEN
        val resolvedPath = path.toAbsolutePath().normalize()
        val line = System.lineSeparator()
        assertEquals(3, exitCode)
        assertEquals("", stdout.toString(Charsets.UTF_8))
        assertEquals(
            "No se ha encontrado el resultado del escaneo \"$resolvedPath\"$line$line" +
                "Asegúrate de que la raíz es \"radiant-devtools\" y \"artifacts\\scan-results.json\" existe.$line" +
                "Asegúrate de que has generado el artefacto mediante el scanner Ruby antes.$line",
            stderr.toString(Charsets.UTF_8),
        )
    }

    @Test
    fun `keeps generic IO handling unchanged`() = runTest {
        // GIVEN
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()
        val repository = object : ScanResultsRepository {
            override suspend fun getScanResults(): ScanResults = throw IOException("permission denied")
        }
        val command = ScanCommand(
            GetScanReport(repository),
            PrintStream(stdout),
            PrintStream(stderr),
            presentation(),
        )

        // WHEN
        val exitCode = command.execute(emptyList())

        // THEN
        val line = System.lineSeparator()
        assertEquals(3, exitCode)
        assertEquals("", stdout.toString(Charsets.UTF_8))
        assertEquals("I/O error: permission denied$line", stderr.toString(Charsets.UTF_8))
    }

    private fun presentation() = PrepareScanPresentation(object : ItemNamesRepository {
        override suspend fun loadNames(): Map<String, String> = error("Should not load names on scan failure")
    }) { ProgressionNames() }

    @Test
    fun `command preserves exit channels and semantics for global map and details`() = runTest {
        for (status in ScanStatus.entries) {
            for (args in listOf(
                emptyList(), listOf("--map", "999"), listOf("--details"),
                listOf("--map", "999", "--details"), listOf("--details", "--map", "999"),
            )) {
                val out = ByteArrayOutputStream()
                val err = ByteArrayOutputStream()
                val repository = object : ScanResultsRepository {
                    override suspend fun getScanResults() = ScanResults(1, status, emptyList(), emptyList(), emptyList(), emptyList())
                }
                val command = ScanCommand(GetScanReport(repository), PrintStream(out), PrintStream(err), presentation())
                assertEquals(if (status == ScanStatus.FAILED) 1 else 0, command.execute(args))
                assertEquals("", err.toString(Charsets.UTF_8))
                val text = out.toString(Charsets.UTF_8)
                assertContains(text, "Estado: ${status.name}")
                if ("--map" in args) {
                    assertTrue("/108" !in text)
                    assertContains(text, "No se han detectado almas para el mapa 999 en este escaneo.")
                } else assertContains(text, "Almas: 0/108")
            }
        }
    }

    @Test
    fun `data failures root help and usage errors keep their established exit channels`() = runTest {
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        var readCount = 0
        var failure: Exception = SerializationException("bad JSON")
        val repository = object : ScanResultsRepository {
            override suspend fun getScanResults(): ScanResults {
                readCount++
                throw failure
            }
        }
        val command = ScanCommand(GetScanReport(repository), PrintStream(out), PrintStream(err), presentation())
        for (exception in listOf(SerializationException("bad JSON"), UnsupportedScanSchemaException(2))) {
            failure = exception
            assertEquals(1, command.execute(emptyList()))
            assertEquals("", out.toString(Charsets.UTF_8))
            assertContains(err.toString(Charsets.UTF_8), "Data error:")
            err.reset()
        }
        val application = CliApplication(listOf(command), PrintStream(out), PrintStream(err))
        assertEquals(0, application.run(listOf("--help")))
        assertContains(out.toString(Charsets.UTF_8), "scan [--map <positive integer>] [--details]")
        assertEquals("", err.toString(Charsets.UTF_8))
        out.reset()
        val previousReads = readCount
        for (args in listOf(
            emptyList(), listOf("unknown"), listOf("scan", "--help"),
            listOf("scan", "--map", "0"), listOf("scan", "--details", "--details"),
        )) {
            assertEquals(2, application.run(args))
            assertEquals("", out.toString(Charsets.UTF_8))
            assertContains(err.toString(Charsets.UTF_8), "Usage error:")
            err.reset()
        }
        assertEquals(previousReads, readCount)
    }
}
