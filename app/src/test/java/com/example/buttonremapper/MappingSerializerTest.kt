/*
 * MIT License
 *
 * Copyright (c) 2026 ButtonReMapper Contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */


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
