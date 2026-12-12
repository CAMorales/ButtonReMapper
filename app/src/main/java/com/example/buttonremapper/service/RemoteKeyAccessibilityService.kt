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


package com.example.buttonremapper.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.buttonremapper.data.MappingRepository
import com.example.buttonremapper.data.RemapperRuntime
import com.example.buttonremapper.domain.KeyEventProcessor
import com.example.buttonremapper.domain.KeyInputEvent
import com.example.buttonremapper.launcher.AppLauncher

class RemoteKeyAccessibilityService : AccessibilityService() {

    private lateinit var repository: MappingRepository
    private lateinit var appLauncher: AppLauncher
    private lateinit var keyEventProcessor: KeyEventProcessor

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")
        repository = MappingRepository.getInstance(applicationContext)
        appLauncher = AppLauncher(applicationContext)
        keyEventProcessor = KeyEventProcessor(
            mappingLookup = { keyCode, scanCode -> repository.getEnabledMapping(keyCode, scanCode) },
            launchAction = { mapping -> appLauncher.launch(mapping) },
            onDiagnosticEvent = { event -> RemapperRuntime.recordDiagnosticEvent(event) },
            onKeyCaptured = { event -> RemapperRuntime.recordCapturedKey(event) },
            onReservedKeyInCapture = { event -> RemapperRuntime.recordReservedKeyInCapture(event) }
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo?.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        keyEventProcessor.reset()
        RemapperRuntime.setServiceConnected(true)
        Log.i(TAG, "onServiceConnected: flags=${serviceInfo?.flags}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: this service does not inspect window contents, text, or UI events.
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || !::keyEventProcessor.isInitialized) {
            return false
        }
        val inputEvent = KeyInputEvent(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            scanCode = event.scanCode,
            deviceName = event.device?.name?.takeIf { it.isNotBlank() } ?: "TV Remote / Input",
            sourceLabel = describeSource(event.source),
            elapsedRealtimeMs = SystemClock.elapsedRealtime(),
            wallTimeMs = System.currentTimeMillis(),
            symbolicNameOverride = KeyEvent.keyCodeToString(event.keyCode)
        )
        return keyEventProcessor.process(inputEvent, RemapperRuntime.processorMode.value)
    }

    override fun onInterrupt() {
        Log.w(TAG, "onInterrupt")
        if (::keyEventProcessor.isInitialized) {
            keyEventProcessor.reset()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.i(TAG, "onUnbind")
        if (::keyEventProcessor.isInitialized) {
            keyEventProcessor.reset()
        }
        RemapperRuntime.setServiceConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Log.i(TAG, "onDestroy")
        if (::keyEventProcessor.isInitialized) {
            keyEventProcessor.reset()
        }
        RemapperRuntime.setServiceConnected(false)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ButtonReMapperSvc"
    }

    private fun describeSource(source: Int): String {
        val parts = mutableListOf<String>()
        if ((source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) parts.add("D-Pad")
        if ((source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD) parts.add("Keyboard/Remote")
        if ((source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) parts.add("Gamepad")
        if ((source and InputDevice.SOURCE_HDMI) == InputDevice.SOURCE_HDMI) parts.add("HDMI-CEC")
        return if (parts.isEmpty()) "Input (0x${source.toString(16)})" else parts.joinToString(", ")
    }
}
