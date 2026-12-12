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
