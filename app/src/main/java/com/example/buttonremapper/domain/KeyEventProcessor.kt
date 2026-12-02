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

/**
 * Pure-Kotlin state machine for AccessibilityService key-event filtering.
 * Guarantees a well-formed key event stream (matching DOWN and UP consumption),
 * suppresses key-repeat re-launches, and avoids launch loops via cooldown debouncing.
 */
class KeyEventProcessor(
    private val mappingLookup: (Int) -> ButtonMapping?,
    private val launchAction: (ButtonMapping) -> Boolean,
    private val onDiagnosticEvent: (DiagnosticKeyEvent) -> Unit = {},
    private val onKeyCaptured: (DiagnosticKeyEvent) -> Unit = {},
    private val onReservedKeyInCapture: (DiagnosticKeyEvent) -> Unit = {},
    private val launchCooldownMs: Long = 450L
) {
    private val consumedDownKeys = mutableSetOf<Int>()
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
        if (event.action == KeyInputEvent.ACTION_UP && consumedDownKeys.remove(event.keyCode)) {
            onDiagnosticEvent(
                toDiagnosticEvent(
                    event = event,
                    disposition = KeyDisposition.CONSUMED_REPEAT_OR_UP,
                    note = "Consumed matching key-up for previously intercepted key-down"
                )
            )
            return true
        }

        val existingMapping = mappingLookup(event.keyCode)
        val note = when {
            KeyCodeCatalog.isReserved(event.keyCode) ->
                "Reserved navigation/power key (cannot be remapped)"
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
        if (event.keyCode in consumedDownKeys) {
            if (event.action == KeyInputEvent.ACTION_UP) {
                consumedDownKeys.remove(event.keyCode)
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

            consumedDownKeys.add(event.keyCode)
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
            else -> event.keyCode in consumedDownKeys
        }
    }

    private fun handleNormalDown(event: KeyInputEvent): Boolean {
        if (event.repeatCount > 0) {
            return if (event.keyCode in consumedDownKeys) {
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

        val mapping = mappingLookup(event.keyCode)
        if (mapping == null || !mapping.enabled) {
            return false
        }

        consumedDownKeys.add(event.keyCode)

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
        return if (consumedDownKeys.remove(event.keyCode)) {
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
