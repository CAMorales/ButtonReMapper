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
        keyCode: Int = KeyCodeCatalog.KEYCODE_BOOKMARK,
        enabled: Boolean = true
    ) = ButtonMapping(
        id = "map-1",
        keyCode = keyCode,
        keyCodeName = KeyCodeCatalog.symbolicName(keyCode),
        scanCode = 156,
        pressType = PressType.SINGLE_PRESS,
        targetPackageName = "com.example.stream",
        cachedAppLabel = "Stream App",
        enabled = enabled
    )

    @Test
    fun `mapped single press launches once on down and consumes matching up`() {
        val launches = mutableListOf<ButtonMapping>()
        val diagnostics = mutableListOf<DiagnosticKeyEvent>()
        val mapping = sampleMapping()

        val processor = KeyEventProcessor(
            mappingLookup = { code -> if (code == mapping.keyCode) mapping else null },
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
    fun `orphan key up is never consumed`() {
        val mapping = sampleMapping()
        val processor = KeyEventProcessor(
            mappingLookup = { code -> if (code == mapping.keyCode) mapping else null },
            launchAction = { true }
        )

        val strayUp = KeyInputEvent(
            keyCode = KeyCodeCatalog.KEYCODE_BOOKMARK,
            action = KeyInputEvent.ACTION_UP,
            elapsedRealtimeMs = 2000L
        )

        assertFalse(processor.process(strayUp, ProcessorMode.NORMAL))
    }

    @Test
    fun `unmapped or disabled keys pass through untouched`() {
        val launches = mutableListOf<ButtonMapping>()
        val disabledMapping = sampleMapping(KeyCodeCatalog.KEYCODE_PROG_RED, enabled = false)
        val processor = KeyEventProcessor(
            mappingLookup = { code -> if (code == disabledMapping.keyCode) disabledMapping else null },
            launchAction = {
                launches.add(it)
                true
            }
        )

        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_PROG_RED, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 1000L),
                ProcessorMode.NORMAL
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_PROG_RED, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 1050L),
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
            mappingLookup = { code -> if (code == mapping.keyCode) mapping else null },
            launchAction = {
                launches.add(it)
                true
            },
            onDiagnosticEvent = { diagnostics.add(it) },
            launchCooldownMs = 450L
        )

        // First press at t=1000
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 1000L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 1050L),
                ProcessorMode.NORMAL
            )
        )

        // Rapid second press at t=1200 (within 450ms cooldown)
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 1200L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 1250L),
                ProcessorMode.NORMAL
            )
        )

        // Third press at t=1600 (after cooldown)
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 1600L),
                ProcessorMode.NORMAL
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 1650L),
                ProcessorMode.NORMAL
            )
        )

        assertEquals(2, launches.size)
        assertTrue(diagnostics.any { it.disposition == KeyDisposition.REMAPPED_COOLDOWN_IGNORED })
    }

    @Test
    fun `diagnostic mode logs events without consuming or launching`() {
        val launches = mutableListOf<ButtonMapping>()
        val diagnostics = mutableListOf<DiagnosticKeyEvent>()
        val mapping = sampleMapping()
        val processor = KeyEventProcessor(
            mappingLookup = { code -> if (code == mapping.keyCode) mapping else null },
            launchAction = {
                launches.add(it)
                true
            },
            onDiagnosticEvent = { diagnostics.add(it) }
        )

        assertFalse(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_DOWN, elapsedRealtimeMs = 500L),
                ProcessorMode.DIAGNOSTIC
            )
        )
        assertFalse(
            processor.process(
                KeyInputEvent(mapping.keyCode, KeyInputEvent.ACTION_UP, elapsedRealtimeMs = 550L),
                ProcessorMode.DIAGNOSTIC
            )
        )

        assertTrue(launches.isEmpty())
        assertEquals(2, diagnostics.size)
        assertTrue(diagnostics.all { it.disposition == KeyDisposition.DIAGNOSTIC_LOGGED })
    }

    @Test
    fun `capture mode captures and consumes non-reserved keys while passing through reserved keys`() {
        val captured = mutableListOf<DiagnosticKeyEvent>()
        val reservedWarnings = mutableListOf<DiagnosticKeyEvent>()
        val processor = KeyEventProcessor(
            mappingLookup = { null },
            launchAction = { false },
            onKeyCaptured = { captured.add(it) },
            onReservedKeyInCapture = { reservedWarnings.add(it) }
        )

        // Reserved D-Pad / Back must pass through so UI remains navigable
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

        // Non-reserved key (GUIDE) should be captured and both DOWN and UP consumed
        assertTrue(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_GUIDE, KeyInputEvent.ACTION_DOWN),
                ProcessorMode.CAPTURE
            )
        )
        assertTrue(
            processor.process(
                KeyInputEvent(KeyCodeCatalog.KEYCODE_GUIDE, KeyInputEvent.ACTION_UP),
                ProcessorMode.CAPTURE
            )
        )
        assertEquals(1, captured.size)
        assertEquals(KeyCodeCatalog.KEYCODE_GUIDE, captured.single().keyCode)
    }
}
