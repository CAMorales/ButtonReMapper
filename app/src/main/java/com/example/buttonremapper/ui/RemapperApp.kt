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
        viewModel.clearCapturedKey()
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
                onAddMapping = {
                    viewModel.clearCapturedKey()
                    currentScreen = AppScreen.Editor()
                },
                onEditMapping = { mapping ->
                    viewModel.clearCapturedKey()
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
                    viewModel.clearCapturedKey()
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
                onBeginCaptureSession = { viewModel.beginCaptureSession() },
                onSetProcessorMode = { mode -> viewModel.setProcessorMode(mode) },
                onClearCapturedKey = { viewModel.clearCapturedKey() },
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                onValidate = { candidate -> viewModel.validateMapping(candidate) },
                onSave = { mapping, replaceConflict ->
                    viewModel.saveMapping(mapping, replaceConflict)
                    viewModel.clearCapturedKey()
                    currentScreen = AppScreen.Home
                },
                onCancel = {
                    viewModel.clearCapturedKey()
                    currentScreen = AppScreen.Home
                }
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
