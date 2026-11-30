package com.jclopez.radiant.devtools.adapter.items

import com.jclopez.radiant.devtools.application.items.ItemNamesRepository
import java.nio.file.Files
import java.nio.file.Path

/** Read-only projection of section ID -> Name; intentionally not a PBS framework. */
class PbsItemNamesRepository(private val path: Path) : ItemNamesRepository {
    override suspend fun loadNames(): Map<String, String> {
        val names = linkedMapOf<String, String>()
        var section: String? = null
        var name: String? = null
        fun finishSection() {
            val id = section ?: return
            val displayName = name ?: throw InvalidItemNamesException("Missing Name for [$id]")
            if (id in names) throw InvalidItemNamesException("Duplicate item [$id]")
            names[id] = displayName
        }
        Files.newBufferedReader(path, Charsets.UTF_8).useLines { lines ->
            lines.forEachIndexed { index, raw ->
                val line = (if (index == 0) raw.removePrefix("\uFEFF") else raw).trim()
                when {
                    line.isEmpty() || line.startsWith("#") -> Unit
                    line.startsWith("[") -> {
                        val match = SECTION.matchEntire(line)
                            ?: throw InvalidItemNamesException("Invalid section at line ${index + 1}")
                        finishSection()
                        section = match.groupValues[1].trim().takeIf { it.isNotEmpty() }
                            ?: throw InvalidItemNamesException("Empty item ID at line ${index + 1}")
                        name = null
                    }
                    line.substringBefore('=').trim() == "Name" -> {
                        if (section == null || '=' !in line || name != null) {
                            throw InvalidItemNamesException("Invalid Name at line ${index + 1}")
                        }
                        name = line.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                            ?: throw InvalidItemNamesException("Empty Name at line ${index + 1}")
                    }
                    // NamePlural, prices, descriptions and other fields are not this port's concern.
                    else -> Unit
                }
            }
        }
        finishSection()
        if (names.isEmpty()) throw InvalidItemNamesException("No item names found")
        return names
    }

    private companion object {
        val SECTION = Regex("""\[([^\[\]]+)]""")
    }
}

class InvalidItemNamesException(message: String) : IllegalArgumentException(message)
