package com.example.buttonremapper.data

import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.LaunchError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

data class CapturedKeyResult(
    val sessionId: Long,
    val event: DiagnosticKeyEvent
)

/**
 * In-memory runtime bridge between RemoteKeyAccessibilityService and the configuration UI.
 * Holds transient service state, diagnostic key logs, and recent launch errors without persisting
 * personal or unrelated device data.
 */
object RemapperRuntime {

    private const val MAX_DIAGNOSTIC_EVENTS = 40

    private val captureSessionCounter = AtomicLong(0L)

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _processorMode = MutableStateFlow(ProcessorMode.NORMAL)
    val processorMode: StateFlow<ProcessorMode> = _processorMode.asStateFlow()

    private val _diagnosticEvents = MutableStateFlow<List<DiagnosticKeyEvent>>(emptyList())
    val diagnosticEvents: StateFlow<List<DiagnosticKeyEvent>> = _diagnosticEvents.asStateFlow()

    private val _lastCapturedKey = MutableStateFlow<CapturedKeyResult?>(null)
    val lastCapturedKey: StateFlow<CapturedKeyResult?> = _lastCapturedKey.asStateFlow()

    private val _lastCaptureReservedNotice = MutableStateFlow<String?>(null)
    val lastCaptureReservedNotice: StateFlow<String?> = _lastCaptureReservedNotice.asStateFlow()

    private val _lastLaunchError = MutableStateFlow<LaunchError?>(null)
    val lastLaunchError: StateFlow<LaunchError?> = _lastLaunchError.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _isServiceConnected.value = connected
    }

    fun setProcessorMode(mode: ProcessorMode) {
        _processorMode.value = mode
        if (mode != ProcessorMode.CAPTURE) {
            _lastCaptureReservedNotice.value = null
        }
    }

    /**
     * Starts a fresh key-capture session with a unique monotonic ID and clears any prior
     * captured key so stale key presses from previous screens can never be replayed.
     */
    fun beginCaptureSession(): Long {
        val newSessionId = captureSessionCounter.incrementAndGet()
        _lastCapturedKey.value = null
        _lastCaptureReservedNotice.value = null
        _processorMode.value = ProcessorMode.CAPTURE
        return newSessionId
    }

    fun recordDiagnosticEvent(event: DiagnosticKeyEvent) {
        _diagnosticEvents.update { current ->
            (listOf(event) + current).take(MAX_DIAGNOSTIC_EVENTS)
        }
    }

    fun recordCapturedKey(event: DiagnosticKeyEvent) {
        val sessionId = captureSessionCounter.get()
        if (sessionId <= 0L || _processorMode.value != ProcessorMode.CAPTURE) return
        _lastCaptureReservedNotice.value = null
        _lastCapturedKey.value = CapturedKeyResult(sessionId = sessionId, event = event)
    }

    fun recordReservedKeyInCapture(event: DiagnosticKeyEvent) {
        if (_processorMode.value != ProcessorMode.CAPTURE) return
        val friendly = KeyCodeCatalog.friendlyName(event.keyCode, event.keyCodeName)
        _lastCaptureReservedNotice.value =
            "$friendly (${event.keyCodeName}, code ${event.keyCode}) is reserved for essential TV navigation or power and cannot be remapped."
    }

    fun clearCapturedKey() {
        captureSessionCounter.incrementAndGet()
        _lastCapturedKey.value = null
        _lastCaptureReservedNotice.value = null
    }

    fun clearDiagnosticEvents() {
        _diagnosticEvents.value = emptyList()
    }

    fun recordLaunchError(error: LaunchError) {
        _lastLaunchError.value = error
    }

    fun clearLaunchError() {
        _lastLaunchError.value = null
    }
}
