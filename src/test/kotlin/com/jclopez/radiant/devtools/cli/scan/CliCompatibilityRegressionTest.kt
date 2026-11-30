package com.jclopez.radiant.devtools.cli.scan

import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import com.jclopez.radiant.devtools.cli.presentation.components.progressionBlock
import com.jclopez.radiant.devtools.cli.presentation.text.TextStyle
import com.jclopez.radiant.devtools.cli.presentation.text.TextWriter
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class CliCompatibilityRegressionTest {
    private fun invoke(root: Path, vararg args: String): Triple<Int, String, String> {
        val urls = generateSequence(javaClass.classLoader) { it.parent }
            .filterIsInstance<URLClassLoader>()
            .flatMap { it.urLs.asSequence() }
            .filter { it.protocol == "file" }
            .map { Path.of(it.toURI()).toString() }
        val classpath = (
            System.getProperty("java.class.path")
                .split(java.io.File.pathSeparator).asSequence() + urls
        ).distinct().joinToString(java.io.File.pathSeparator)
        val process = ProcessBuilder(
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", classpath, "com.jclopez.radiant.devtools.cli.MainKt",
            ) + args
        ).directory(root.toFile()).apply {
            environment()["HOME"] = root.toString()
            environment()["TMPDIR"] = root.toString()
        }.start()
        val stdout = process.inputStream.readAllBytes().toString(Charsets.UTF_8)
        val stderr = process.errorStream.readAllBytes().toString(Charsets.UTF_8)
        return Triple(process.waitFor(), stdout, stderr)
    }

    // S2: omission of blank fields, not merely a renamed empty label.
    @Test
    fun `blank stage has no presentation field`() {
        for (stage in listOf("", "   ")) {
            val writer = TextWriter(TextStyle(76))
            writer.progressionBlock(stage, ProgressionNames())
            assertEquals("", writer.toString())
        }
    }

    // S4/S5: go through the public entry point with isolated CWD and streams.
    @Test
    fun `legacy rejected forms preserve their error message`() {
        val root = Files.createTempDirectory("rdt-usage-")
        try {
            for (args in listOf(
                arrayOf("scan", "--help"), arrayOf("scan", "--map"),
                arrayOf("scan", "extra"), arrayOf("scan", "--map", "999", "--map", "999"),
            )) {
                val (exit, stdout, stderr) = invoke(root, *args)
                assertEquals(2, exit)
                assertEquals("", stdout)
                assertEquals(
                    "Usage error: expected at most one '--map <positive integer>' option",
                    stderr.lineSequence().first(),
                )
            }
        } finally {
            Files.deleteIfExists(root)
        }
    }

    // S5: both slash conventions are determined by the host filesystem.
    @Test
    fun `unreadable artifact preserves legacy relative error path`() {
        val root = Files.createTempDirectory("rdt-unreadable-")
        val path = root.resolve("artifacts/scan-results.json")
        try {
            Files.createDirectories(path)
            val (exit, stdout, stderr) = invoke(root, "scan")
            assertEquals(3, exit)
            assertEquals("", stdout)
            val relative = Path.of("artifacts/scan-results.json").toString()
            // Windows names the path; Unix readers may instead say "Is a directory".
            val reason = if (System.getProperty("os.name").startsWith("Windows")) relative else "Is a directory"
            assertEquals("I/O error: $reason${System.lineSeparator()}", stderr)
        } finally {
            Files.deleteIfExists(path)
            Files.deleteIfExists(path.parent)
            Files.deleteIfExists(root)
        }
    }
}
