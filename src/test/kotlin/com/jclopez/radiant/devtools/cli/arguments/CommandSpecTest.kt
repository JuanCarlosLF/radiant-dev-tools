package com.jclopez.radiant.devtools.cli.arguments

import com.jclopez.radiant.devtools.cli.help.HelpTextRenderer
import com.jclopez.radiant.devtools.cli.scan.ScanCommandSpec
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CommandSpecTest {
    @Test
    fun `one specification drives accepted combinations and help`() {
        for (args in listOf(
            emptyList(), listOf("--map", "999"), listOf("--details"),
            listOf("--map", "999", "--details"), listOf("--details", "--map", "999"),
        )) {
            val parsed = ArgumentParser.parse(ScanCommandSpec.command, args)
            assertEquals(args.contains("--details"), parsed[ScanCommandSpec.details] ?: false)
            if ("--map" in args) assertEquals(999, parsed[ScanCommandSpec.map]?.value)
            else assertNull(parsed[ScanCommandSpec.map])
        }
        val help = HelpTextRenderer.render(listOf(ScanCommandSpec.command))
        assertContains(help, "scan [--map <positive integer>] [--details]")
        assertContains(help, "scan --map 999 --details")
        assertContains(help, "JSON")
    }

    @Test
    fun `existing map validation and strict no-positional grammar remain`() {
        for (args in listOf(
            listOf("--map"), listOf("--map", "0"), listOf("--map", "-1"),
            listOf("--map", "abc"), listOf("--map", "2147483648"),
            listOf("--map", "1", "--map", "2"), listOf("--details", "--details"),
            listOf("--details", "true"), listOf("999"), listOf("--help"),
            listOf("--map", "1", "extra"),
        )) {
            assertFailsWith<UsageException>(args.toString()) {
                ArgumentParser.parse(ScanCommandSpec.command, args)
            }
        }
    }
}
