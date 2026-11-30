package com.jclopez.radiant.devtools.cli

import com.jclopez.radiant.devtools.cli.arguments.CommandSpec

interface CliCommand {
    val spec: CommandSpec
    val name: String get() = spec.name
    val usage: String get() = spec.usage

    suspend fun execute(args: List<String>): Int
}
