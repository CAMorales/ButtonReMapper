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


package com.example.buttonremapper.domain

import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.KeyDisposition

enum class ProcessorMode {
    NORMAL,
    DIAGNOSTIC,
    CAPTURE
}

data class KeyInputEvent(
    val keyCode: Int,
    val action: Int,
    val repeatCount: Int = 0,
    val scanCode: Int = 0,
    val deviceName: String = "Unknown device",
    val sourceLabel: String = "Remote / Keyboard",
    val elapsedRealtimeMs: Long = 0L,
    val wallTimeMs: Long = 0L,
    val symbolicNameOverride: String? = null
) {
    companion object {
        const val ACTION_DOWN = 0
        const val ACTION_UP = 1
    }
}

private data class ConsumedKey(
    val keyCode: Int,
    val scanCode: Int
)

/**
 * Pure-Kotlin state machine for AccessibilityService key-event filtering.
 * Guarantees a well-formed key event stream (matching DOWN and UP consumption),
 * distinguishes buttons sharing a keyCode by scanCode, suppresses key-repeat re-launches,
 * and avoids launch loops via cooldown debouncing.
 */
class KeyEventProcessor(
    private val mappingLookup: (keyCode: Int, scanCode: Int) -> ButtonMapping?,
    private val launchAction: (ButtonMapping) -> Boolean,
    private val onDiagnosticEvent: (DiagnosticKeyEvent) -> Unit = {},
    private val onKeyCaptured: (DiagnosticKeyEvent) -> Unit = {},
    private val onReservedKeyInCapture: (DiagnosticKeyEvent) -> Unit = {},
    private val launchCooldownMs: Long = 450L
) {
    private val consumedDownKeys = mutableSetOf<ConsumedKey>()
    private var lastLaunchElapsedMs: Long = -1L
    private var nextEventId: Long = 1L

    @Synchronized
    fun reset() {
        consumedDownKeys.clear()
        lastLaunchElapsedMs = -1L
    }

    @Synchronized
    fun process(event: KeyInputEvent, mode: ProcessorMode): Boolean {
        return when (mode) {
            ProcessorMode.DIAGNOSTIC -> processDiagnostic(event)
            ProcessorMode.CAPTURE -> processCapture(event)
            ProcessorMode.NORMAL -> processNormal(event)
        }
    }

    private fun processDiagnostic(event: KeyInputEvent): Boolean {
        val keyId = ConsumedKey(event.keyCode, event.scanCode)
        if (keyId in consumedDownKeys) {
            if (event.action == KeyInputEvent.ACTION_UP) {
                consumedDownKeys.remove(keyId)
                onDiagnosticEvent(
                    toDiagnosticEvent(
                        event = event,
                        disposition = KeyDisposition.DIAGNOSTIC_LOGGED,
                        note = "Observed & intercepted key-up in test mode"
                    )
                )
            } else {
                onDiagnosticEvent(
                    toDiagnosticEvent(
                        event = event,
                        disposition = KeyDisposition.CONSUMED_REPEAT_OR_UP,
                        note = "Suppressed repeat in test mode"
                    )
                )
            }
            return true
        }

        val existingMapping = mappingLookup(event.keyCode, event.scanCode)
        val isReserved = KeyCodeCatalog.isReserved(event.keyCode)

        if (!isReserved && event.action == KeyInputEvent.ACTION_DOWN && event.repeatCount == 0) {
            consumedDownKeys.add(keyId)
            val note = if (existingMapping != null && existingMapping.enabled) {
                "Intercepted in test mode (mapped to ${existingMapping.cachedAppLabel}; launch suppressed)"
            } else {
                "Observed & intercepted in test mode (remappable; original action suppressed)"
            }
            onDiagnosticEvent(
                toDiagnosticEvent(
                    event = event,
                    disposition = KeyDisposition.DIAGNOSTIC_LOGGED,
                    note = note
                )
            )
            return true
        }

        val note = when {
            isReserved ->
                "Reserved navigation/power key (passed to system; cannot be remapped)"
            existingMapping != null && existingMapping.enabled ->
                "Currently mapped to ${existingMapping.cachedAppLabel} (not launched during test mode)"
            else ->
                "Received by AccessibilityService (remappable)"
        }
        onDiagnosticEvent(
            toDiagnosticEvent(
                event = event,
                disposition = KeyDisposition.DIAGNOSTIC_LOGGED,
                note = note
            )
        )
        return false
    }

    private fun processCapture(event: KeyInputEvent): Boolean {
        val keyId = ConsumedKey(event.keyCode, event.scanCode)
        if (keyId in consumedDownKeys) {
            if (event.action == KeyInputEvent.ACTION_UP) {
                consumedDownKeys.remove(keyId)
            }
            return true
        }

        if (event.action == KeyInputEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (KeyCodeCatalog.isReserved(event.keyCode)) {
                val diagnostic = toDiagnosticEvent(
                    event = event,
                    disposition = KeyDisposition.PASSED_THROUGH,
                    note = "Reserved navigation/power key cannot be captured"
                )
                onDiagnosticEvent(diagnostic)
                onReservedKeyInCapture(diagnostic)
                return false
            }

            consumedDownKeys.add(keyId)
            val diagnostic = toDiagnosticEvent(
                event = event,
                disposition = KeyDisposition.CAPTURED_FOR_EDITOR,
                note = KeyCodeCatalog.cautionMessage(event.keyCode) ?: "Captured for mapping"
            )
            onDiagnosticEvent(diagnostic)
            onKeyCaptured(diagnostic)
            return true
        }

        return false
    }

    private fun processNormal(event: KeyInputEvent): Boolean {
        return when (event.action) {
            KeyInputEvent.ACTION_DOWN -> handleNormalDown(event)
            KeyInputEvent.ACTION_UP -> handleNormalUp(event)
            else -> ConsumedKey(event.keyCode, event.scanCode) in consumedDownKeys
        }
    }

    private fun handleNormalDown(event: KeyInputEvent): Boolean {
        val keyId = ConsumedKey(event.keyCode, event.scanCode)
        if (event.repeatCount > 0) {
            return if (keyId in consumedDownKeys) {
                onDiagnosticEvent(
                    toDiagnosticEvent(
                        event = event,
                        disposition = KeyDisposition.CONSUMED_REPEAT_OR_UP,
                        note = "Suppressed key-repeat event"
                    )
                )
                true
            } else {
                false
            }
        }

        val mapping = mappingLookup(event.keyCode, event.scanCode)
        if (mapping == null || !mapping.enabled) {
            return false
        }

        consumedDownKeys.add(keyId)

        val now = event.elapsedRealtimeMs
        if (lastLaunchElapsedMs >= 0L && (now - lastLaunchElapsedMs) < launchCooldownMs) {
            onDiagnosticEvent(
                toDiagnosticEvent(
                    event = event,
                    disposition = KeyDisposition.REMAPPED_COOLDOWN_IGNORED,
                    note = "Ignored launch within ${launchCooldownMs}ms cooldown"
                )
            )
            return true
        }

        lastLaunchElapsedMs = now
        val launched = launchAction(mapping)
        onDiagnosticEvent(
            toDiagnosticEvent(
                event = event,
                disposition = if (launched) {
                    KeyDisposition.REMAPPED_LAUNCHED
                } else {
                    KeyDisposition.REMAPPED_LAUNCH_FAILED
                },
                note = if (launched) {
                    "Launched ${mapping.cachedAppLabel} (${mapping.targetPackageName})"
                } else {
                    "Failed to launch ${mapping.cachedAppLabel} (${mapping.targetPackageName})"
                }
            )
        )
        return true
    }

    private fun handleNormalUp(event: KeyInputEvent): Boolean {
        val keyId = ConsumedKey(event.keyCode, event.scanCode)
        return if (consumedDownKeys.remove(keyId)) {
            onDiagnosticEvent(
                toDiagnosticEvent(
                    event = event,
                    disposition = KeyDisposition.CONSUMED_REPEAT_OR_UP,
                    note = "Consumed matching key-up"
                )
            )
            true
        } else {
            false
        }
    }

    private fun toDiagnosticEvent(
        event: KeyInputEvent,
        disposition: KeyDisposition,
        note: String?
    ): DiagnosticKeyEvent {
        val symbolic = KeyCodeCatalog.symbolicName(event.keyCode) { event.symbolicNameOverride ?: "KEYCODE_$it" }
        val actionLabel = when (event.action) {
            KeyInputEvent.ACTION_DOWN -> "DOWN"
            KeyInputEvent.ACTION_UP -> "UP"
            else -> "ACTION_${event.action}"
        }
        return DiagnosticKeyEvent(
            id = nextEventId++,
            timestampMs = event.wallTimeMs,
            keyCode = event.keyCode,
            keyCodeName = symbolic,
            scanCode = event.scanCode,
            action = event.action,
            actionLabel = actionLabel,
            repeatCount = event.repeatCount,
            deviceName = event.deviceName,
            sourceLabel = event.sourceLabel,
            disposition = disposition,
            note = note
        )
    }
}
