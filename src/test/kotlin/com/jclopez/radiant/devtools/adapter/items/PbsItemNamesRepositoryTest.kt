package com.jclopez.radiant.devtools.adapter.items

import java.nio.file.Files
import kotlin.io.path.readBytes
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class PbsItemNamesRepositoryTest {
    @Test
    fun `reads only names preserving accents and ignoring unrelated fields without writes`() = runTest {
        val path = Files.createTempFile("rdt-items-", ".txt")
        try {
            path.writeText("\uFEFF# comment\n[POTION]\nName = Poción\nNamePlural = Pociones\nPocket = 2\n\n[POKEBALL]\nName = Poké Ball\n")
            val before = path.readBytes().toList()
            assertEquals(mapOf("POTION" to "Poción", "POKEBALL" to "Poké Ball"),
                PbsItemNamesRepository(path).loadNames())
            assertEquals(before, path.readBytes().toList())
            path.writeText("[POTION]\nName = Otro nombre\n")
            assertEquals("Otro nombre", PbsItemNamesRepository(path).loadNames()["POTION"])
        } finally {
            Files.deleteIfExists(path)
        }
    }

    @Test
    fun `malformed name sections fail explicitly instead of silently overwriting`() = runTest {
        val path = Files.createTempFile("rdt-bad-items-", ".txt")
        try {
            for (text in listOf(
                "[POTION]\nName =\n",
                "[POTION]\nName = A\n[POTION]\nName = B\n",
                "[POTION]\nName = A\nName = B\n",
                "[POTION]\nPocket = 2\n",
                "Name = Poción\n",
                "[POTION\nName = Poción\n",
            )) {
                path.writeText(text)
                assertFailsWith<InvalidItemNamesException> { PbsItemNamesRepository(path).loadNames() }
            }
        } finally {
            Files.deleteIfExists(path)
        }
    }
}
