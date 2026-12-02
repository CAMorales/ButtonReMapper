package com.example.buttonremapper.data

import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.LaunchError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory runtime bridge between RemoteKeyAccessibilityService and the configuration UI.
 * Holds transient service state, diagnostic key logs, and recent launch errors without persisting
 * personal or unrelated device data.
 */
object RemapperRuntime {

    private const val MAX_DIAGNOSTIC_EVENTS = 40

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _processorMode = MutableStateFlow(ProcessorMode.NORMAL)
    val processorMode: StateFlow<ProcessorMode> = _processorMode.asStateFlow()

    private val _diagnosticEvents = MutableStateFlow<List<DiagnosticKeyEvent>>(emptyList())
    val diagnosticEvents: StateFlow<List<DiagnosticKeyEvent>> = _diagnosticEvents.asStateFlow()

    private val _lastCapturedKey = MutableStateFlow<DiagnosticKeyEvent?>(null)
    val lastCapturedKey: StateFlow<DiagnosticKeyEvent?> = _lastCapturedKey.asStateFlow()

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

    fun recordDiagnosticEvent(event: DiagnosticKeyEvent) {
        _diagnosticEvents.update { current ->
            (listOf(event) + current).take(MAX_DIAGNOSTIC_EVENTS)
        }
    }

    fun recordCapturedKey(event: DiagnosticKeyEvent) {
        _lastCaptureReservedNotice.value = null
        _lastCapturedKey.value = event
    }

    fun recordReservedKeyInCapture(event: DiagnosticKeyEvent) {
        val friendly = KeyCodeCatalog.friendlyName(event.keyCode, event.keyCodeName)
        _lastCaptureReservedNotice.value =
            "$friendly (${event.keyCodeName}, code ${event.keyCode}) is reserved for essential TV navigation or power and cannot be remapped."
    }

    fun clearCapturedKey() {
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
