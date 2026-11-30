package com.jclopez.radiant.devtools.cli.configuration

import java.nio.file.Path

/** Explicit workspace convention: the launcher preserves caller CWD. No root discovery. */
class ProjectPaths(workspace: Path) {
    private val root = workspace.toAbsolutePath().normalize()
    // Keep the original relative path in I/O errors when caller supplies relative CWD.
    val scanResults: Path = workspace.resolve("artifacts/scan-results.json").normalize()
    val progression: Path = root.resolve("catalogs/progression.json")
    val itemNames: Path = root.resolve("../PBS/items.txt").normalize()
}
