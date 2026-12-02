package com.example.buttonremapper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.DiagnosticKeyEvent

sealed interface AppScreen {
    data object Home : AppScreen
    data object KeyTester : AppScreen
    data class Editor(
        val existingMapping: ButtonMapping? = null,
        val initialKeyEvent: DiagnosticKeyEvent? = null
    ) : AppScreen

    data object Limitations : AppScreen
}

@Composable
fun RemapperApp(viewModel: RemapperViewModel) {
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }

    val serviceStatus by viewModel.serviceStatus.collectAsState()
    val mappings by viewModel.mappings.collectAsState()
    val launchablePackages by viewModel.launchablePackages.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoadingApps by viewModel.isLoadingApps.collectAsState()
    val diagnosticEvents by viewModel.diagnosticEvents.collectAsState()
    val lastCapturedKey by viewModel.lastCapturedKey.collectAsState()
    val lastCaptureReservedNotice by viewModel.lastCaptureReservedNotice.collectAsState()
    val lastLaunchError by viewModel.lastLaunchError.collectAsState()

    BackHandler(enabled = currentScreen != AppScreen.Home) {
        currentScreen = AppScreen.Home
    }

    when (val screen = currentScreen) {
        AppScreen.Home -> {
            HomeScreen(
                serviceStatus = serviceStatus,
                mappings = mappings,
                launchablePackages = launchablePackages,
                isLoadingApps = isLoadingApps,
                lastLaunchError = lastLaunchError,
                loadAppIcon = { pkg -> viewModel.loadAppIcon(pkg) },
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                onOpenKeyTester = { currentScreen = AppScreen.KeyTester },
                onAddMapping = { currentScreen = AppScreen.Editor() },
                onEditMapping = { mapping ->
                    currentScreen = AppScreen.Editor(existingMapping = mapping)
                },
                onToggleMapping = { mapping, enabled ->
                    viewModel.setMappingEnabled(mapping.id, enabled)
                },
                onDeleteMapping = { mapping ->
                    viewModel.deleteMapping(mapping.id)
                },
                onOpenLimitations = { currentScreen = AppScreen.Limitations },
                onDismissLaunchError = { viewModel.clearLaunchError() }
            )
        }

        AppScreen.KeyTester -> {
            KeyTesterScreen(
                serviceStatus = serviceStatus,
                diagnosticEvents = diagnosticEvents,
                onSetProcessorMode = { mode -> viewModel.setProcessorMode(mode) },
                onClearLog = { viewModel.clearDiagnosticEvents() },
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                onMapCapturedKey = { event ->
                    currentScreen = AppScreen.Editor(initialKeyEvent = event)
                },
                onBack = { currentScreen = AppScreen.Home }
            )
        }

        is AppScreen.Editor -> {
            MappingEditorScreen(
                existingMapping = screen.existingMapping,
                initialKeyEvent = screen.initialKeyEvent,
                serviceStatus = serviceStatus,
                installedApps = installedApps,
                isLoadingApps = isLoadingApps,
                lastCapturedKey = lastCapturedKey,
                lastCaptureReservedNotice = lastCaptureReservedNotice,
                loadAppIcon = { pkg -> viewModel.loadAppIcon(pkg) },
                onSetProcessorMode = { mode -> viewModel.setProcessorMode(mode) },
                onClearCapturedKey = { viewModel.clearCapturedKey() },
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                onValidate = { candidate -> viewModel.validateMapping(candidate) },
                onSave = { mapping, replaceConflict ->
                    viewModel.saveMapping(mapping, replaceConflict)
                    currentScreen = AppScreen.Home
                },
                onCancel = { currentScreen = AppScreen.Home }
            )
        }

        AppScreen.Limitations -> {
            LimitationsScreen(
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                onBack = { currentScreen = AppScreen.Home }
            )
        }
    }
}
