package com.jclopez.radiant.devtools.cli.presentation.text

data class TextStyle(val width: Int = 76) {
    init {
        require(width >= 24) { "Text width must be at least 24 columns" }
    }

    companion object {
        fun terminal() = TextStyle(System.getenv("COLUMNS")?.toIntOrNull()?.coerceIn(24, 120) ?: 76)
    }
}
