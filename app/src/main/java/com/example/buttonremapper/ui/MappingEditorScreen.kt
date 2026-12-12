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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.buttonremapper.data.CapturedKeyResult
import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.InstalledAppInfo
import com.example.buttonremapper.model.MappingValidationResult
import com.example.buttonremapper.model.PressType
import com.example.buttonremapper.service.ServiceStatus
import com.example.buttonremapper.ui.theme.StatusPill
import com.example.buttonremapper.ui.theme.TvActionButton
import com.example.buttonremapper.ui.theme.TvBackground
import com.example.buttonremapper.ui.theme.TvBorderSubtle
import com.example.buttonremapper.ui.theme.TvError
import com.example.buttonremapper.ui.theme.TvErrorContainer
import com.example.buttonremapper.ui.theme.TvLayout
import com.example.buttonremapper.ui.theme.TvPrimary
import com.example.buttonremapper.ui.theme.TvSelectableCard
import com.example.buttonremapper.ui.theme.TvSuccess
import com.example.buttonremapper.ui.theme.TvSuccessContainer
import com.example.buttonremapper.ui.theme.TvSurface
import com.example.buttonremapper.ui.theme.TvSurfaceElevated
import com.example.buttonremapper.ui.theme.TvTextPrimary
import com.example.buttonremapper.ui.theme.TvTextSecondary
import com.example.buttonremapper.ui.theme.TvWarning
import com.example.buttonremapper.ui.theme.TvWarningContainer
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

private enum class AppFilter {
    ALL,
    TV_ONLY,
    OTHER_ONLY
}

@Composable
fun MappingEditorScreen(
    existingMapping: ButtonMapping?,
    initialKeyEvent: DiagnosticKeyEvent?,
    serviceStatus: ServiceStatus,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    lastCapturedKey: CapturedKeyResult?,
    lastCaptureReservedNotice: String?,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    onBeginCaptureSession: () -> Long,
    onSetProcessorMode: (ProcessorMode) -> Unit,
    onClearCapturedKey: () -> Unit,
    onOpenAccessibilitySettings: () -> Boolean,
    onValidate: (ButtonMapping) -> MappingValidationResult,
    onSave: (ButtonMapping, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    val isEditMode = existingMapping != null
    val mappingId = remember(existingMapping) { existingMapping?.id ?: UUID.randomUUID().toString() }

    var selectedKeyCode by remember(existingMapping, initialKeyEvent) {
        mutableIntStateOf(existingMapping?.keyCode ?: initialKeyEvent?.keyCode ?: KeyCodeCatalog.KEYCODE_UNKNOWN)
    }
    var selectedKeyCodeName by remember(existingMapping, initialKeyEvent) {
        mutableStateOf(existingMapping?.keyCodeName ?: initialKeyEvent?.keyCodeName ?: "")
    }
    var selectedScanCode by remember(existingMapping, initialKeyEvent) {
        mutableIntStateOf(existingMapping?.scanCode ?: initialKeyEvent?.scanCode ?: 0)
    }
    var selectedPackageName by remember(existingMapping) {
        mutableStateOf(existingMapping?.targetPackageName ?: "")
    }
    var selectedAppLabel by remember(existingMapping) {
        mutableStateOf(existingMapping?.cachedAppLabel ?: "")
    }
    var enabled by remember(existingMapping) {
        mutableStateOf(existingMapping?.enabled ?: true)
    }

    var isCapturingKey by remember(existingMapping, initialKeyEvent) {
        mutableStateOf(existingMapping == null && initialKeyEvent == null)
    }
    var activeCaptureSessionId by remember { mutableLongStateOf(0L) }
    var captureTimedOut by remember { mutableStateOf(false) }

    var appFilter by remember { mutableStateOf(AppFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val primaryFocusRequester = remember { FocusRequester() }
    val firstAppFocusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(isCapturingKey, lifecycleOwner) {
        if (isCapturingKey) {
            activeCaptureSessionId = onBeginCaptureSession()
        } else {
            activeCaptureSessionId = 0L
            onClearCapturedKey()
            onSetProcessorMode(ProcessorMode.NORMAL)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (isCapturingKey) {
                        activeCaptureSessionId = onBeginCaptureSession()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    activeCaptureSessionId = 0L
                    onClearCapturedKey()
                    onSetProcessorMode(ProcessorMode.NORMAL)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeCaptureSessionId = 0L
            onClearCapturedKey()
            onSetProcessorMode(ProcessorMode.NORMAL)
        }
    }

    LaunchedEffect(isCapturingKey, activeCaptureSessionId, lastCapturedKey) {
        val captured = lastCapturedKey
        if (
            isCapturingKey &&
            activeCaptureSessionId != 0L &&
            captured != null &&
            captured.sessionId == activeCaptureSessionId
        ) {
            selectedKeyCode = captured.event.keyCode
            selectedKeyCodeName = captured.event.keyCodeName
            selectedScanCode = captured.event.scanCode
            isCapturingKey = false
            captureTimedOut = false
            onClearCapturedKey()
        }
    }

    LaunchedEffect(isCapturingKey, serviceStatus.isOperational) {
        captureTimedOut = false
        if (isCapturingKey && serviceStatus.isOperational) {
            delay(6.seconds)
            captureTimedOut = true
        }
    }

    val candidate = ButtonMapping(
        id = mappingId,
        keyCode = selectedKeyCode,
        keyCodeName = selectedKeyCodeName.ifBlank { KeyCodeCatalog.symbolicName(selectedKeyCode) },
        scanCode = selectedScanCode,
        pressType = PressType.SINGLE_PRESS,
        targetPackageName = selectedPackageName,
        cachedAppLabel = selectedAppLabel.ifBlank { selectedPackageName },
        enabled = enabled
    )

    val validationResult = remember(
        candidate.keyCode,
        candidate.scanCode,
        candidate.pressType,
        candidate.targetPackageName,
        candidate.id,
        installedApps
    ) {
        onValidate(candidate)
    }

    val filteredApps = remember(installedApps, appFilter, searchQuery) {
        val query = searchQuery.trim()
        installedApps.filter { app ->
            val matchesFilter = when (appFilter) {
                AppFilter.ALL -> true
                AppFilter.TV_ONLY -> app.isLeanbackApp
                AppFilter.OTHER_ONLY -> !app.isLeanbackApp
            }
            val matchesQuery = query.isEmpty() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LaunchedEffect(isCapturingKey) {
        if (isCapturingKey) {
            runCatching { primaryFocusRequester.requestFocus() }
        } else if (selectedPackageName.isBlank() && filteredApps.isNotEmpty()) {
            val focusedApp = runCatching { firstAppFocusRequester.requestFocus() }.isSuccess
            if (!focusedApp) {
                runCatching { primaryFocusRequester.requestFocus() }
            }
        } else {
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground)
            .padding(
                horizontal = TvLayout.ScreenHorizontalPadding,
                vertical = TvLayout.ScreenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEditMode) "Edit Button Mapping" else "Add Button Mapping",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Step 1: Capture remote key  •  Step 2: Pick target app  •  Step 3: Save",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TvActionButton(
                onClick = onCancel,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Text("Cancel")
            }
        }

        if (isCapturingKey) {
            KeyCapturePanel(
                serviceStatus = serviceStatus,
                captureTimedOut = captureTimedOut,
                reservedNotice = lastCaptureReservedNotice,
                hasExistingKey = selectedKeyCode > KeyCodeCatalog.KEYCODE_UNKNOWN,
                cancelFocusRequester = primaryFocusRequester,
                onOpenSettings = { onOpenAccessibilitySettings() },
                onCancelCapture = {
                    if (selectedKeyCode > KeyCodeCatalog.KEYCODE_UNKNOWN) {
                        isCapturingKey = false
                    } else {
                        onCancel()
                    }
                }
            )
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Left pane: Selected key summary, validation, and save controls
                SelectedKeyAndSaveCard(
                    candidate = candidate,
                    validationResult = validationResult,
                    recaptureFocusRequester = primaryFocusRequester,
                    onRecapture = { isCapturingKey = true },
                    onToggleEnabled = { enabled = !enabled },
                    onSave = { replaceConflict ->
                        onSave(candidate, replaceConflict)
                    },
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                )

                // Right pane: Target app filters + full-height launchable apps list
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target App:",
                            style = MaterialTheme.typography.titleMedium
                        )

                        TvActionButton(
                            onClick = { appFilter = AppFilter.ALL },
                            emphasized = appFilter == AppFilter.ALL,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("All (${installedApps.size})")
                        }
                        TvActionButton(
                            onClick = { appFilter = AppFilter.TV_ONLY },
                            emphasized = appFilter == AppFilter.TV_ONLY,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("TV (${installedApps.count { it.isLeanbackApp }})")
                        }
                        TvActionButton(
                            onClick = { appFilter = AppFilter.OTHER_ONLY },
                            emphasized = appFilter == AppFilter.OTHER_ONLY,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Other (${installedApps.count { !it.isLeanbackApp }})")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Optional search filter...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TvPrimary,
                            unfocusedBorderColor = TvBorderSubtle,
                            focusedTextColor = TvTextPrimary,
                            unfocusedTextColor = TvTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLoadingApps) {
                            item {
                                Text(
                                    text = "Loading launchable apps...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TvTextSecondary
                                )
                            }
                        } else if (filteredApps.isEmpty()) {
                            item {
                                Text(
                                    text = "No matching launchable apps found.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TvTextSecondary
                                )
                            }
                        } else {
                            itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                                AppSelectionRow(
                                    app = app,
                                    selected = app.packageName == selectedPackageName,
                                    loadAppIcon = loadAppIcon,
                                    modifier = if (index == 0) {
                                        Modifier.focusRequester(firstAppFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                    onSelect = {
                                        selectedPackageName = app.packageName
                                        selectedAppLabel = app.label
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCapturePanel(
    serviceStatus: ServiceStatus,
    captureTimedOut: Boolean,
    reservedNotice: String?,
    hasExistingKey: Boolean,
    cancelFocusRequester: FocusRequester,
    onOpenSettings: () -> Unit,
    onCancelCapture: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(2.dp, TvPrimary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = TvPrimary,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Press the remote button you want to map...",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = "If your TV delivers that button to AccessibilityService, it will be captured automatically. Essential TV keys (D-pad directions, Select, Back, Home, Power) are reserved so you can always control your TV.",
                style = MaterialTheme.typography.bodyLarge,
                color = TvTextSecondary
            )

            if (!serviceStatus.isOperational) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TvErrorContainer.copy(alpha = 0.7f),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TvError)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Accessibility Key Service is disabled. Enable it in Settings to capture remote buttons.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TvActionButton(onClick = onOpenSettings, emphasized = true) {
                            Icon(Icons.Rounded.Settings, contentDescription = null)
                            Text("Open Settings")
                        }
                    }
                }
            }

            if (reservedNotice != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TvWarningContainer.copy(alpha = 0.7f),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TvWarning)
                ) {
                    Text(
                        text = reservedNotice,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (captureTimedOut) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TvWarningContainer.copy(alpha = 0.7f),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, TvWarning)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = TvWarning
                        )
                        Text(
                            text = "No key detected yet. If you pressed a dedicated app, Voice Assistant, Input, or Power button and nothing happened, your TV firmware is intercepting that key before third-party apps see it—so it cannot be remapped here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionButton(
                    onClick = onCancelCapture,
                    modifier = Modifier.focusRequester(cancelFocusRequester)
                ) {
                    Text(if (hasExistingKey) "Keep Previous Key" else "Cancel Capture")
                }
            }
        }
    }
}

@Composable
private fun SelectedKeyAndSaveCard(
    candidate: ButtonMapping,
    validationResult: MappingValidationResult,
    recaptureFocusRequester: FocusRequester,
    onRecapture: () -> Unit,
    onToggleEnabled: () -> Unit,
    onSave: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TvBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Key: ${KeyCodeCatalog.friendlyName(candidate.keyCode, candidate.keyCodeName)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    text = "${candidate.keyCodeName} (${candidate.keyCode})",
                    containerColor = TvSurfaceElevated,
                    textColor = TvPrimary
                )
                if (candidate.scanCode > 0) {
                    StatusPill(
                        text = "Scan ${candidate.scanCode}",
                        containerColor = TvSurfaceElevated,
                        textColor = TvTextSecondary
                    )
                }
                StatusPill(
                    text = candidate.pressType.displayLabel,
                    containerColor = TvSurfaceElevated,
                    textColor = TvTextSecondary
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = TvSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, TvBorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Selected Target App",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvTextSecondary
                    )
                    if (candidate.targetPackageName.isBlank()) {
                        Text(
                            text = "None yet — select an app on the right →",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary
                        )
                    } else {
                        Text(
                            text = candidate.cachedAppLabel,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = candidate.targetPackageName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (validationResult) {
                is MappingValidationResult.Valid -> {
                    validationResult.warnings.forEach { warning ->
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvWarning
                        )
                    }
                }

                is MappingValidationResult.Invalid -> {
                    validationResult.errors.forEach { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvError
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionButton(
                    onClick = onRecapture,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(recaptureFocusRequester),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null)
                    Text(
                        text = "Change Key",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TvActionButton(
                    onClick = onToggleEnabled,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    StatusPill(
                        text = if (candidate.enabled) "Enabled" else "Disabled",
                        containerColor = if (candidate.enabled) TvSuccessContainer else TvSurfaceElevated,
                        textColor = if (candidate.enabled) TvSuccess else TvTextSecondary
                    )
                }
            }

            when (validationResult) {
                is MappingValidationResult.Valid -> {
                    TvActionButton(
                        onClick = { onSave(false) },
                        emphasized = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Text("Save Mapping")
                    }
                }

                is MappingValidationResult.Invalid -> {
                    if (validationResult.conflictingMappingId != null && candidate.targetPackageName.isNotBlank()) {
                        TvActionButton(
                            onClick = { onSave(true) },
                            emphasized = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text("Replace Existing")
                        }
                    } else {
                        TvActionButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text("Save Mapping")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSelectionRow(
    app: InstalledAppInfo,
    selected: Boolean,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = loadAppIcon(app.packageName)
    }

    TvSelectableCard(
        onClick = onSelect,
        selected = selected,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TvSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = iconBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = TvTextSecondary
                        )
                    }
                }

                Column {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (app.isLeanbackApp) "TV App" else "Standard App",
                    containerColor = TvSurfaceElevated,
                    textColor = if (app.isLeanbackApp) TvPrimary else TvTextSecondary
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = TvSuccess
                    )
                }
            }
        }
    }
}
