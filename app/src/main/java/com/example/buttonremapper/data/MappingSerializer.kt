package com.example.buttonremapper.data

import com.example.buttonremapper.model.ButtonMapping
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object MappingSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    fun encode(mappings: List<ButtonMapping>): String {
        return json.encodeToString(mappings)
    }

    fun decode(raw: String?): List<ButtonMapping> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<ButtonMapping>>(raw)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }
}
