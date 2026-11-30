package com.jclopez.radiant.devtools.adapter.progression

import com.jclopez.radiant.devtools.cli.configuration.ProjectPaths
import java.nio.file.Files
import kotlin.io.path.writeText
import kotlin.test.*

class JsonProgressionNamesReaderTest {
    @Test
    fun `loads labels without implementing unlock or availability rules`() {
        val path = Files.createTempFile("rdt-labels-", ".json")
        try {
            path.writeText("""{"schema_version":1,"stages":[{"id":"s","name":"Tramo","unlocks":["c"]}],"capabilities":[{"id":"c","name":"Corte"}]}""")
            val names = JsonProgressionNamesReader(path).read()
            assertEquals(mapOf("s" to "Tramo"), names.stages)
            assertEquals(mapOf("c" to "Corte"), names.capabilities)
            for (text in listOf(
                """{"schema_version":2,"stages":[],"capabilities":[]}""",
                """{"schema_version":1,"stages":[]}""",
                """{"schema_version":1,"stages":[{"id":"s","name":""}],"capabilities":[]}""",
                """{"schema_version":1,"stages":[],"capabilities":[{"id":"c","name":"A"},{"id":"c","name":"B"}]}""",
                "not JSON",
            )) {
                path.writeText(text)
                assertFailsWith<IllegalArgumentException> { JsonProgressionNamesReader(path).read() }
            }
        } finally {
            Files.deleteIfExists(path)
        }
    }

    @Test
    fun `all file adapters receive paths from explicit workspace instead of installation`() {
        val root = java.nio.file.Path.of("workspace").toAbsolutePath().normalize()
        val paths = ProjectPaths(root)
        assertEquals(root.resolve("artifacts/scan-results.json"), paths.scanResults)
        assertEquals(root.resolve("catalogs/progression.json"), paths.progression)
        assertEquals(root.parent.resolve("PBS/items.txt"), paths.itemNames)
    }
}
