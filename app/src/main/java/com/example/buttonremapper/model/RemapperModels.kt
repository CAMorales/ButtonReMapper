package com.example.buttonremapper.model

import kotlinx.serialization.Serializable

@Serializable
enum class PressType(val displayLabel: String) {
    SINGLE_PRESS("Single press")
}

/**
 * Local representation of a user-configured remote button mapping.
 * Stores only key identifiers and the target app package ID—no personal or device tracking data.
 */
@Serializable
data class ButtonMapping(
    val id: String,
    val keyCode: Int,
    val keyCodeName: String,
    val scanCode: Int = 0,
    val pressType: PressType = PressType.SINGLE_PRESS,
    val targetPackageName: String,
    val cachedAppLabel: String,
    val enabled: Boolean = true
)

enum class KeyDisposition(val label: String) {
    REMAPPED_LAUNCHED("Launched mapped app"),
    REMAPPED_LAUNCH_FAILED("Mapped app launch failed"),
    REMAPPED_COOLDOWN_IGNORED("Ignored (launch cooldown)"),
    CONSUMED_REPEAT_OR_UP("Consumed (repeat / key-up)"),
    CAPTURED_FOR_EDITOR("Captured for mapping"),
    DIAGNOSTIC_LOGGED("Observed (diagnostic pass-through)"),
    PASSED_THROUGH("Passed to system")
}

data class DiagnosticKeyEvent(
    val id: Long,
    val timestampMs: Long,
    val keyCode: Int,
    val keyCodeName: String,
    val scanCode: Int,
    val action: Int,
    val actionLabel: String,
    val repeatCount: Int,
    val deviceName: String,
    val sourceLabel: String,
    val disposition: KeyDisposition,
    val note: String? = null
)

data class LaunchError(
    val timestampMs: Long,
    val keyCode: Int,
    val keyCodeName: String,
    val targetPackageName: String,
    val appLabel: String,
    val message: String
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isLeanbackApp: Boolean
)

sealed interface MappingValidationResult {
    data class Valid(val warnings: List<String> = emptyList()) : MappingValidationResult
    data class Invalid(
        val errors: List<String>,
        val conflictingMappingId: String? = null
    ) : MappingValidationResult
}
