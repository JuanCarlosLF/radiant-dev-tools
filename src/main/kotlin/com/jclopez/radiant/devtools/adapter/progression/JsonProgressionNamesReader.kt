package com.jclopez.radiant.devtools.adapter.progression

import com.jclopez.radiant.devtools.application.progression.ProgressionNames
import java.nio.file.Path
import kotlin.io.path.readText
import kotlinx.serialization.json.*

/** Names-only projection, not a progression/availability validator. */
class JsonProgressionNamesReader(private val path: Path) {
    fun read(): ProgressionNames {
        val root = Json.parseToJsonElement(path.readText().removePrefix("\uFEFF")).jsonObject
        require(root["schema_version"]?.jsonPrimitive?.intOrNull == 1) {
            "Unsupported progression schema"
        }
        fun names(key: String): Map<String, String> {
            val entries = requireNotNull(root[key]?.jsonArray) { "Missing $key" }
            val result = linkedMapOf<String, String>()
            for (entry in entries) {
                val fields = entry.jsonObject
                val id = fields["id"]?.jsonPrimitive?.takeIf { it.isString }?.content
                val name = fields["name"]?.jsonPrimitive?.takeIf { it.isString }?.content
                require(!id.isNullOrBlank() && !name.isNullOrBlank()) { "Invalid name in $key" }
                require(id !in result) { "Duplicate name ID $id" }
                result[id] = name
            }
            return result
        }
        return ProgressionNames(names("stages"), names("capabilities"))
    }
}
