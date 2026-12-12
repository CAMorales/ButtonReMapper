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

import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.KeyEventProcessor
import com.example.buttonremapper.domain.KeyInputEvent
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.KeyDisposition
import com.example.buttonremapper.model.PressType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyEventProcessorTest {

    private fun sampleMapping(
        id: String = "map-1",
        keyCode: Int = KeyCodeCatalog.KEYCODE_BOOKMARK,
        scanCode: Int = 156,
        targetPackage: String = "com.example.stream",
        appLabel: String = "Stream App",
        enabled: Boolean = true
    ) = ButtonMapping(
        id = id,
        keyCode = keyCode,
        keyCodeName = KeyCodeCatalog.symbolicName(keyCode),
        scanCode = scanCode,
        pressType = PressType.SINGLE_PRESS,
        targetPackageName = targetPackage,
        cachedAppLabel = appLabel,
        enabled = enabled
    )

    @Test
    fun `mapped single press launches once on down and consumes matching up`() {
        val launches = mutableListOf<ButtonMapping>()
        val diagnostics = mutableListOf<DiagnosticKeyEvent>()
        val mapping = sampleMapping()

        val processor = KeyEventProcessor(
            mappingLookup = { code, scan ->
                if (code == mapping.keyCode && scan == mapping.scanCode) mapping else null
            },
            launchAction = {
                launches.add(it)
                true
            },
            onDiagnosticEvent = { diagnostics.add(it) },
            launchCooldownMs = 450L
        )

        val down = KeyInputEvent(
            keyCode = KeyCodeCatalog.KEYCODE_BOOKMARK,
            action = KeyInputEvent.ACTION_DOWN,
            repeatCount = 0,
            scanCode = mapping.scanCode,
            elapsedRealtimeMs = 1000L
        )
        val repeat1 = down.copy(repeatCount = 1, elapsedRealtimeMs = 1150L)
        val repeat2 = down.copy(repeatCount = 2, elapsedRealtimeMs = 1300L)
        val up = down.copy(action = KeyInputEvent.ACTION_UP, repeatCount = 0, elapsedRealtimeMs = 1350L)

        assertTrue(processor.process(down, ProcessorMode.NORMAL))
        assertTrue(processor.process(repeat1, ProcessorMode.NORMAL))
        assertTrue(processor.process(repeat2, ProcessorMode.NORMAL))
        assertTrue(processor.process(up, ProcessorMode.NORMAL))

        assertEquals(1, launches.size)
        assertEquals(KeyDisposition.REMAPPED_LAUNCHED, diagnostics.first().disposition)
        assertEquals(KeyDisposition.CONSUMED_REPEAT_OR_UP, diagnostics.last().disposition)
    }

    @Test
    fun `distinct scanCodes sharing same keyCode launch separate apps and unmapped scanCode passes through`() {
        val launches = mutableListOf<ButtonMapping>()
        val youtubeBtn = sampleMapping(
            id = "m-yt",
            keyCode = 196,
            scanCode = 701,
            targetPackage = "com.example.crunchyroll",
            appLabel = "Crunchyroll"
        )
        val primeBtn = sampleMapping(
            id = "m-prime",
            keyCode = 196,
            scanCode = 702,
            targetPackage = "com.example.plex",
            appLabel = "Plex"
        )
        val mappings = listOf(youtubeBtn, primeBtn).associateBy { it.keyCode to it.scanCode }

        val processor = KeyEventProcessor(
            mappingLookup = { code, scan -> mappings[code to scan] },
            launchAction = {
                launches.add(it)
                true
            },
            launchCooldownMs = 100L
        )

        // Button 1 (scan=701) -> launches Crunchyroll
        assertTrue(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_DOWN, scanCode = 701, elapsedRealtimeMs = 1000L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_UP, scanCode = 701, elapsedRealtimeMs = 1040L),
                ProcessorMode.NORMAL
            )
        )

        // Button 2 (scan=702) -> launches Plex
        assertTrue(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_DOWN, scanCode = 702, elapsedRealtimeMs = 1500L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_UP, scanCode = 702, elapsedRealtimeMs = 1540L),
                ProcessorMode.NORMAL
            )
        )

        // Button 3 (scan=703, unmapped) -> passes through to system untouched
        assertFalse(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_DOWN, scanCode = 703, elapsedRealtimeMs = 2000L),
                ProcessorMode.NORMAL
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(196, KeyInputEvent.ACTION_UP, scanCode = 703, elapsedRealtimeMs = 2040L),
                ProcessorMode.NORMAL
            )
        )

        assertEquals(listOf("com.example.crunchyroll", "com.example.plex"), launches.map { it.targetPackageName })
    }

    @Test
    fun `orphan key up is never consumed`() {
        val mapping = sampleMapping()
        val processor = KeyEventProcessor(
            mappingLookup = { code, scan ->
                if (code == mapping.keyCode && scan == mapping.scanCode) mapping else null
            },
            launchAction = { true }
        )

        val strayUp = KeyInputEvent(
            keyCode = KeyCodeCatalog.KEYCODE_BOOKMARK,
            action = KeyInputEvent.ACTION_UP,
            scanCode = mapping.scanCode,
            elapsedRealtimeMs = 2000L
        )

        assertFalse(processor.process(strayUp, ProcessorMode.NORMAL))
    }

    @Test
    fun `unmapped or disabled keys pass through untouched`() {
        val launches = mutableListOf<ButtonMapping>()
        val disabledMapping = sampleMapping(keyCode = KeyCodeCatalog.KEYCODE_PROG_RED, scanCode = 398, enabled = false)
        val processor = KeyEventProcessor(
            mappingLookup = { code, scan ->
                if (code == disabledMapping.keyCode && scan == disabledMapping.scanCode) disabledMapping else null
            },
            launchAction = {
                launches.add(it)
                true
            }
        )

        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_PROG_RED, KeyInputEvent.ACTION_DOWN, scanCode = 398, elapsedRealtimeMs = 1000L),
                ProcessorMode.NORMAL
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_PROG_RED, KeyInputEvent.ACTION_UP, scanCode = 398, elapsedRealtimeMs = 1050L),
                ProcessorMode.NORMAL
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_DPAD_CENTER, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 1100L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(launches.isEmpty())
    }

    @Test
    fun `cooldown prevents rapid repeat launches while still preserving well-formed stream`() {
        val launches = mutableListOf<ButtonMapping>()
        val diagnostics = mutableListOf<DiagnosticKeyEvent>()
        val mapping = sampleMapping()
        val processor = KeyEventProcessor(
            mappingLookup = { code, scan ->
                if (code == mapping.keyCode && scan == mapping.scanCode) mapping else null
            },
            launchAction = {
                launches.add(it)
                true
            },
            onDiagnosticEvent = { diagnostics.add(it) },
            launchCooldownMs = 450L
        )

        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, scanCode = mapping.scanCode, elapsedRealtimeMs = 1000L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, scanCode = mapping.scanCode, elapsedRealtimeMs = 1050L),
                ProcessorMode.NORMAL
            )
        )

        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, scanCode = mapping.scanCode, elapsedRealtimeMs = 1200L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, scanCode = mapping.scanCode, elapsedRealtimeMs = 1250L),
                ProcessorMode.NORMAL
            )
        )

        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, scanCode = mapping.scanCode, elapsedRealtimeMs = 1600L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, scanCode = mapping.scanCode, elapsedRealtimeMs = 1650L),
                ProcessorMode.NORMAL
            )
        )

        assertEquals(2, launches.size)
        assertTrue(diagnostics.any { it.disposition == KeyDisposition.REMAPPED_COOLDOWN_IGNORED })
    }

    @Test
    fun `diagnostic mode intercepts non-reserved keys without launching and passes through reserved keys`() {
        val launches = mutableListOf<ButtonMapping>()
        val diagnostics = mutableListOf<DiagnosticKeyEvent>()
        val mapping = sampleMapping()
        val processor = KeyEventProcessor(
            mappingLookup = { code, scan ->
                if (code == mapping.keyCode && scan == mapping.scanCode) mapping else null
            },
            launchAction = {
                launches.add(it)
                true
            },
            onDiagnosticEvent = { diagnostics.add(it) }
        )

        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, scanCode = mapping.scanCode, elapsedRealtimeMs = 500L),
                ProcessorMode.DIAGNOSTIC
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, scanCode = mapping.scanCode, elapsedRealtimeMs = 550L),
                ProcessorMode.DIAGNOSTIC
            )
        )

        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_BACK, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 600L),
                ProcessorMode.DIAGNOSTIC
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_BACK, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 650L),
                ProcessorMode.DIAGNOSTIC
            )
        )

        assertTrue(launches.isEmpty())
        assertEquals(4, diagnostics.size)
        assertTrue(diagnostics.all { it.disposition == KeyDisposition.DIAGNOSTIC_LOGGED })
    }

    @Test
    fun `capture mode captures and consumes non-reserved keys while passing through reserved keys`() {
        val captured = mutableListOf<DiagnosticKeyEvent>()
        val reservedWarnings = mutableListOf<DiagnosticKeyEvent>()
        val processor = KeyEventProcessor(
            mappingLookup = { _, _ -> null },
            launchAction = { false },
            onKeyCaptured = { captured.add(it) },
            onReservedKeyInCapture = { reservedWarnings.add(it) }
        )

        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_BACK, KeyInputEvent.ACTION_DOWN),
                ProcessorMode.CAPTURE
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_BACK, KeyInputEvent.ACTION_UP),
                ProcessorMode.CAPTURE
            )
        )
        assertEquals(1, reservedWarnings.size)
        assertTrue(captured.isEmpty())

        assertTrue(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_GUIDE, KeyInputEvent.ACTION_DOWN, scanCode = 365),
                ProcessorMode.CAPTURE
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_GUIDE, KeyInputEvent.ACTION_UP, scanCode = 365),
                ProcessorMode.CAPTURE
            )
        )
        assertEquals(1, captured.size)
        assertEquals(KeyCodeCatalog.KEYCODE_GUIDE, captured.single().keyCode)
        assertEquals(365, captured.single().scanCode)
    }
}
