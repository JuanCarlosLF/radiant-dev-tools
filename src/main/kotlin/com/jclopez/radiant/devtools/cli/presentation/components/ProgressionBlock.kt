package com.jclopez.radiant.devtools.cli.presentation.components

import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import com.jclopez.radiant.devtools.cli.presentation.text.TextWriter

fun TextWriter.progressionBlock(stageId: String, names: ProgressionNames) {
    if (stageId.isBlank()) return
    val label = names.stages[stageId]?.let { "$it ($stageId)" } ?: stageId
    line("  Tramo: $label")
}

fun requirementLabel(requirements: List<String>, names: ProgressionNames): String =
    if (requirements.isEmpty()) "" else " · Requiere: " +
        requirements.joinToString(", ") { names.capabilities[it] ?: it }
