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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.service.ServiceStatus
import com.example.buttonremapper.ui.theme.StatusPill
import com.example.buttonremapper.ui.theme.TvActionButton
import com.example.buttonremapper.ui.theme.TvBackground
import com.example.buttonremapper.ui.theme.TvBorderSubtle
import com.example.buttonremapper.ui.theme.TvError
import com.example.buttonremapper.ui.theme.TvErrorContainer
import com.example.buttonremapper.ui.theme.TvLayout
import com.example.buttonremapper.ui.theme.TvPrimary
import com.example.buttonremapper.ui.theme.TvSuccess
import com.example.buttonremapper.ui.theme.TvSuccessContainer
import com.example.buttonremapper.ui.theme.TvSurface
import com.example.buttonremapper.ui.theme.TvSurfaceElevated
import com.example.buttonremapper.ui.theme.TvTextPrimary
import com.example.buttonremapper.ui.theme.TvTextSecondary
import com.example.buttonremapper.ui.theme.TvWarning
import com.example.buttonremapper.ui.theme.TvWarningContainer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

@Composable
fun KeyTesterScreen(
    serviceStatus: ServiceStatus,
    diagnosticEvents: List<DiagnosticKeyEvent>,
    onSetProcessorMode: (ProcessorMode) -> Unit,
    onClearLog: () -> Unit,
    onOpenAccessibilitySettings: () -> Boolean,
    onMapCapturedKey: (DiagnosticKeyEvent) -> Unit,
    onBack: () -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    var noEventTimeoutReached by remember { mutableStateOf(false) }
    var showManualNoEventWarning by remember { mutableStateOf(false) }
    val latestEvent = diagnosticEvents.firstOrNull()

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        onSetProcessorMode(ProcessorMode.DIAGNOSTIC)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> onSetProcessorMode(ProcessorMode.DIAGNOSTIC)
                Lifecycle.Event.ON_PAUSE -> onSetProcessorMode(ProcessorMode.NORMAL)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onSetProcessorMode(ProcessorMode.NORMAL)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { backFocusRequester.requestFocus() }
    }

    LaunchedEffect(serviceStatus.isOperational, diagnosticEvents.size) {
        noEventTimeoutReached = false
        if (serviceStatus.isOperational) {
            delay(6.seconds)
            noEventTimeoutReached = true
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Test Remote Key (Diagnostic Mode)",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Press remote buttons to inspect their keyCode and scanCode. Non-reserved buttons are intercepted here so they won't launch other apps during testing.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvActionButton(onClick = { showManualNoEventWarning = !showManualNoEventWarning }) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                    Text("Button Not Detected?")
                }
                TvActionButton(onClick = onClearLog, enabled = diagnosticEvents.isNotEmpty()) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Text("Clear Log")
                }
                TvActionButton(
                    onClick = onBack,
                    modifier = Modifier.focusRequester(backFocusRequester)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Text("Back")
                }
            }
        }

        if (!serviceStatus.isOperational) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = TvErrorContainer.copy(alpha = 0.65f),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, TvError)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp)
                    ) {
                        Text(
                            text = "Accessibility Service Is Disabled",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Enable \"ButtonReMapper Key Service\" in Accessibility Settings first, then return here to test your remote buttons.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary
                        )
                    }
                    TvActionButton(
                        onClick = { onOpenAccessibilitySettings() },
                        emphasized = true
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                        Text("Open Settings")
                    }
                }
            }
        }

        if ((noEventTimeoutReached && diagnosticEvents.isEmpty()) || showManualNoEventWarning) {
            NoKeyDetectedWarningCard()
        }

        LatestKeyCard(
            latestEvent = latestEvent,
            onMapCapturedKey = onMapCapturedKey
        )

        Text(
            text = "Recent Received Events (${diagnosticEvents.size})",
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (diagnosticEvents.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = TvSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, TvBorderSubtle)
                    ) {
                        Text(
                            text = "Waiting for key events from AccessibilityService...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TvTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(diagnosticEvents, key = { it.id }) { item ->
                    DiagnosticEventRow(item)
                }
            }
        }
    }
}

@Composable
private fun NoKeyDetectedWarningCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TvWarningContainer.copy(alpha = 0.7f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TvWarning)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = TvWarning
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "No key event detected? That button may be unsupported on this device.",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvTextPrimary
                )
                Text(
                    text = "Many TV manufacturers and streaming boxes intercept dedicated app keys (Netflix, Prime Video, YouTube), Voice Assistant, Input, or Power buttons in firmware before Android sends them to third-party apps. If pressing a button produces no event here while the service is enabled, a regular non-root app cannot remap it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextPrimary.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun LatestKeyCard(
    latestEvent: DiagnosticKeyEvent?,
    onMapCapturedKey: (DiagnosticKeyEvent) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TvPrimary.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (latestEvent == null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Latest Captured Key: None yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Press any button on your remote to inspect its keyCode, scanCode, and DOWN/UP sequence.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                val isReserved = KeyCodeCatalog.isReserved(latestEvent.keyCode)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = KeyCodeCatalog.friendlyName(latestEvent.keyCode, latestEvent.keyCodeName),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        StatusPill(
                            text = "${latestEvent.keyCodeName} (${latestEvent.keyCode})",
                            containerColor = TvSurfaceElevated,
                            textColor = TvPrimary
                        )
                        StatusPill(
                            text = if (isReserved) "Reserved Key" else "Remappable",
                            containerColor = if (isReserved) TvWarningContainer else TvSuccessContainer,
                            textColor = if (isReserved) TvWarning else TvSuccess
                        )
                    }

                    Text(
                        text = "Action: ${latestEvent.actionLabel} | ScanCode: ${latestEvent.scanCode} | Repeat: ${latestEvent.repeatCount} | Input: ${latestEvent.deviceName} (${latestEvent.sourceLabel})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextPrimary.copy(alpha = 0.85f)
                    )
                    latestEvent.note?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary
                        )
                    }
                }

                if (!isReserved) {
                    TvActionButton(
                        onClick = { onMapCapturedKey(latestEvent) },
                        emphasized = true
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("Map This Key")
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticEventRow(event: DiagnosticKeyEvent) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }
    val timeText = remember(event.timestampMs) {
        if (event.timestampMs > 0L) formatter.format(Date(event.timestampMs)) else "--:--:--"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, TvBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextSecondary
                )
                StatusPill(
                    text = event.actionLabel,
                    containerColor = TvSurfaceElevated,
                    textColor = TvPrimary
                )
                Text(
                    text = "${KeyCodeCatalog.friendlyName(event.keyCode, event.keyCodeName)} — ${event.keyCodeName} (${event.keyCode})",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Text(
                text = "scan=${event.scanCode} repeat=${event.repeatCount} • ${event.disposition.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = TvTextSecondary
            )
        }
    }
}
