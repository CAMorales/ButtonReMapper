package com.example.buttonremapper

import com.example.buttonremapper.data.MappingSerializer
import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.PressType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MappingSerializerTest {

    @Test
    fun `round trip preserves mappings`() {
        val original = listOf(
            ButtonMapping(
                id = "m1",
                keyCode = KeyCodeCatalog.KEYCODE_BOOKMARK,
                keyCodeName = "KEYCODE_BOOKMARK",
                scanCode = 156,
                pressType = PressType.SINGLE_PRESS,
                targetPackageName = "com.example.player",
                cachedAppLabel = "Player",
                enabled = true
            ),
            ButtonMapping(
                id = "m2",
                keyCode = KeyCodeCatalog.KEYCODE_PROG_BLUE,
                keyCodeName = "KEYCODE_PROG_BLUE",
                scanCode = 401,
                pressType = PressType.SINGLE_PRESS,
                targetPackageName = "com.example.news",
                cachedAppLabel = "News",
                enabled = false
            )
        )

        val encoded = MappingSerializer.encode(original)
        val decoded = MappingSerializer.decode(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun `corrupt or blank json returns empty list without throwing`() {
        assertTrue(MappingSerializer.decode(null).isEmpty())
        assertTrue(MappingSerializer.decode("").isEmpty())
        assertTrue(MappingSerializer.decode("{not valid json").isEmpty())
    }
}
