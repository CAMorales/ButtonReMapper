package com.example.buttonremapper

import com.example.buttonremapper.data.RemapperRuntime
import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.KeyDisposition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemapperRuntimeTest {

    private fun sampleEvent(keyCode: Int = KeyCodeCatalog.KEYCODE_BOOKMARK) = DiagnosticKeyEvent(
        id = 1L,
        timestampMs = 1000L,
        keyCode = keyCode,
        keyCodeName = KeyCodeCatalog.symbolicName(keyCode),
        scanCode = 100,
        action = 0,
        actionLabel = "DOWN",
        repeatCount = 0,
        deviceName = "Sony Remote",
        sourceLabel = "Keyboard/Remote",
        disposition = KeyDisposition.CAPTURED_FOR_EDITOR
    )

    @Test
    fun `beginCaptureSession clears prior captured key and issues a new session id`() {
        val session1 = RemapperRuntime.beginCaptureSession()
        RemapperRuntime.recordCapturedKey(sampleEvent(196))
        assertEquals(session1, RemapperRuntime.lastCapturedKey.value?.sessionId)

        val session2 = RemapperRuntime.beginCaptureSession()
        assertNotEquals(session1, session2)
        assertNull(RemapperRuntime.lastCapturedKey.value)
        assertEquals(ProcessorMode.CAPTURE, RemapperRuntime.processorMode.value)

        RemapperRuntime.clearCapturedKey()
        RemapperRuntime.setProcessorMode(ProcessorMode.NORMAL)
    }
}
