package com.jclopez.radiant.devtools.application.progression

/** Read-only labels; carries no unlock or availability rules. */
data class ProgressionNames(
    val stages: Map<String, String> = emptyMap(),
    val capabilities: Map<String, String> = emptyMap(),
)
