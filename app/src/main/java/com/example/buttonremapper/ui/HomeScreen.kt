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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.LaunchError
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

@Composable
fun HomeScreen(
    serviceStatus: ServiceStatus,
    mappings: List<ButtonMapping>,
    launchablePackages: Set<String>,
    isLoadingApps: Boolean,
    lastLaunchError: LaunchError?,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    onOpenAccessibilitySettings: () -> Boolean,
    onOpenKeyTester: () -> Unit,
    onAddMapping: () -> Unit,
    onEditMapping: (ButtonMapping) -> Unit,
    onToggleMapping: (ButtonMapping, Boolean) -> Unit,
    onDeleteMapping: (ButtonMapping) -> Unit,
    onOpenLimitations: () -> Unit,
    onDismissLaunchError: () -> Unit
) {
    val initialFocusRequester = remember { FocusRequester() }
    var pendingDeleteMapping by remember { mutableStateOf<ButtonMapping?>(null) }
    var showSettingsFallbackDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { initialFocusRequester.requestFocus() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground),
        contentPadding = PaddingValues(
            horizontal = TvLayout.ScreenHorizontalPadding,
            vertical = TvLayout.ScreenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ButtonReMapper",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Android TV remote button launcher — non-root AccessibilityService",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        onClick = onOpenKeyTester,
                        modifier = if (serviceStatus.isOperational) {
                            Modifier.focusRequester(initialFocusRequester)
                        } else {
                            Modifier
                        }
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null)
                        Text("Test Remote Key")
                    }

                    TvActionButton(
                        onClick = onAddMapping,
                        emphasized = serviceStatus.isOperational
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("Add Mapping")
                    }

                    TvActionButton(onClick = onOpenLimitations) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                        Text("Limitations & Help")
                    }
                }
            }
        }

        item {
            ServiceStatusCard(
                serviceStatus = serviceStatus,
                settingsButtonModifier = if (!serviceStatus.isOperational) {
                    Modifier.focusRequester(initialFocusRequester)
                } else {
                    Modifier
                },
                onOpenSettings = {
                    val opened = onOpenAccessibilitySettings()
                    if (!opened) {
                        showSettingsFallbackDialog = true
                    }
                }
            )
        }

        if (lastLaunchError != null) {
            item {
                LaunchErrorBanner(
                    error = lastLaunchError,
                    onDismiss = onDismissLaunchError
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configured Mappings (${mappings.size})",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Only keys delivered by your TV firmware to AccessibilityService can work.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (mappings.isEmpty()) {
            item {
                EmptyMappingsCard(
                    onOpenKeyTester = onOpenKeyTester,
                    onAddMapping = onAddMapping
                )
            }
        } else {
            items(mappings, key = { it.id }) { mapping ->
                val isAppAvailable = isLoadingApps || mapping.targetPackageName in launchablePackages
                MappingRowCard(
                    mapping = mapping,
                    isAppAvailable = isAppAvailable,
                    loadAppIcon = loadAppIcon,
                    onToggle = { onToggleMapping(mapping, !mapping.enabled) },
                    onEdit = { onEditMapping(mapping) },
                    onDelete = { pendingDeleteMapping = mapping }
                )
            }
        }
    }

    pendingDeleteMapping?.let { mapping ->
        ConfirmDeleteDialog(
            mapping = mapping,
            onDismiss = { pendingDeleteMapping = null },
            onConfirm = {
                onDeleteMapping(mapping)
                pendingDeleteMapping = null
            }
        )
    }

    if (showSettingsFallbackDialog) {
        SettingsFallbackDialog(onDismiss = { showSettingsFallbackDialog = false })
    }
}

@Composable
private fun ServiceStatusCard(
    serviceStatus: ServiceStatus,
    settingsButtonModifier: Modifier,
    onOpenSettings: () -> Unit
) {
    val containerColor = when {
        serviceStatus.isOperational -> TvSuccessContainer.copy(alpha = 0.45f)
        serviceStatus.isEnabledInSystem -> TvWarningContainer.copy(alpha = 0.55f)
        else -> TvSurface
    }
    val statusPillText = when {
        serviceStatus.isOperational -> "Enabled & Connected"
        serviceStatus.isEnabledInSystem -> "Enabled (Awaiting Connection)"
        else -> "Disabled"
    }
    val statusPillColor = when {
        serviceStatus.isOperational -> TvSuccessContainer
        serviceStatus.isEnabledInSystem -> TvWarningContainer
        else -> TvErrorContainer
    }
    val statusPillTextColor = when {
        serviceStatus.isOperational -> TvSuccess
        serviceStatus.isEnabledInSystem -> TvWarning
        else -> TvError
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TvBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (serviceStatus.isOperational) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.WarningAmber
                        },
                        contentDescription = null,
                        tint = statusPillTextColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Accessibility Key Service",
                        style = MaterialTheme.typography.titleMedium
                    )
                    StatusPill(
                        text = statusPillText,
                        containerColor = statusPillColor,
                        textColor = statusPillTextColor
                    )
                }

                Text(
                    text = if (serviceStatus.isOperational) {
                        "Service is active and listening only for your mapped remote key events. Use \"Test Remote Key\" to check which buttons your TV delivers."
                    } else {
                        "Android requires you to enable \"ButtonReMapper Key Service\" manually in System Accessibility Settings. This app cannot enable it silently, and some TV manufacturers intercept dedicated streaming, assistant, or power keys before third-party apps see them."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextPrimary.copy(alpha = 0.88f)
                )
            }

            TvActionButton(
                onClick = onOpenSettings,
                emphasized = !serviceStatus.isOperational,
                modifier = settingsButtonModifier
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null)
                Text("Open Accessibility Settings")
            }
        }
    }
}

@Composable
private fun LaunchErrorBanner(
    error: LaunchError,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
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
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = TvError
                )
                Column {
                    Text(
                        text = "Mapped App Launch Error (${KeyCodeCatalog.friendlyName(error.keyCode, error.keyCodeName)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary
                    )
                    Text(
                        text = error.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextPrimary.copy(alpha = 0.9f)
                    )
                }
            }

            TvActionButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun EmptyMappingsCard(
    onOpenKeyTester: () -> Unit,
    onAddMapping: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TvBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "No remote button mappings configured yet",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Recommended workflow: 1) Enable the Accessibility Key Service in Settings, 2) Open \"Test Remote Key\" to verify which buttons on your exact TV remote reach the service, and 3) Select \"Add Mapping\" to assign a supported button to an installed app.",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionButton(onClick = onOpenKeyTester) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null)
                    Text("Test Remote Key First")
                }
                TvActionButton(onClick = onAddMapping, emphasized = true) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("Add First Mapping")
                }
            }
        }
    }
}

@Composable
private fun MappingRowCard(
    mapping: ButtonMapping,
    isAppAvailable: Boolean,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, mapping.targetPackageName) {
        value = loadAppIcon(mapping.targetPackageName)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TvSurface,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.5.dp,
            color = if (!isAppAvailable) TvError.copy(alpha = 0.8f) else TvBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Key + Target Info
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TvSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = iconBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = mapping.cachedAppLabel,
                            modifier = Modifier.size(40.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = TvTextSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = KeyCodeCatalog.friendlyName(mapping.keyCode, mapping.keyCodeName),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "${mapping.keyCodeName} (${mapping.keyCode})",
                            containerColor = TvSurfaceElevated,
                            textColor = TvPrimary
                        )
                        if (mapping.scanCode > 0) {
                            StatusPill(
                                text = "Scan ${mapping.scanCode}",
                                containerColor = TvSurfaceElevated,
                                textColor = TvTextSecondary
                            )
                        }
                        StatusPill(
                            text = mapping.pressType.displayLabel,
                            containerColor = TvSurfaceElevated,
                            textColor = TvTextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Launches: ${mapping.cachedAppLabel} (${mapping.targetPackageName})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isAppAvailable) {
                            StatusPill(
                                text = "App missing / unlaunchable",
                                containerColor = TvErrorContainer,
                                textColor = TvError
                            )
                        }
                    }
                }
            }

            // D-pad accessible actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvActionButton(
                    onClick = onToggle,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    StatusPill(
                        text = if (mapping.enabled) "Enabled" else "Disabled",
                        containerColor = if (mapping.enabled) TvSuccessContainer else TvSurface,
                        textColor = if (mapping.enabled) TvSuccess else TvTextSecondary
                    )
                }

                TvActionButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                    Text("Edit")
                }

                TvActionButton(
                    onClick = onDelete,
                    destructive = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                    Text("Delete")
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    mapping: ButtonMapping,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { cancelFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = TvSurface,
            border = androidx.compose.foundation.BorderStroke(2.dp, TvBorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Delete Mapping?",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Remove the mapping from ${KeyCodeCatalog.friendlyName(mapping.keyCode, mapping.keyCodeName)} to ${mapping.cachedAppLabel}?",
                    style = MaterialTheme.typography.bodyLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvActionButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(cancelFocusRequester)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    TvActionButton(
                        onClick = onConfirm,
                        destructive = true
                    ) {
                        Text("Delete")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsFallbackDialog(onDismiss: () -> Unit) {
    val okFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { okFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = TvSurface,
            border = androidx.compose.foundation.BorderStroke(2.dp, TvBorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Open Accessibility Settings Manually",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "This device could not open Accessibility Settings directly. On your TV, open System Settings → Device Preferences (or System) → Accessibility → Services → ButtonReMapper Key Service, and enable it.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvActionButton(
                        onClick = onDismiss,
                        emphasized = true,
                        modifier = Modifier.focusRequester(okFocusRequester)
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }
}
