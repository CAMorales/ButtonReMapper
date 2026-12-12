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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.example.buttonremapper.ui.theme.TvActionButton
import com.example.buttonremapper.ui.theme.TvBackground
import com.example.buttonremapper.ui.theme.TvLayout
import com.example.buttonremapper.ui.theme.TvSelectableCard
import com.example.buttonremapper.ui.theme.TvTextPrimary

@Composable
fun LimitationsScreen(
    onOpenAccessibilitySettings: () -> Boolean,
    onBack: () -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { backFocusRequester.requestFocus() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground),
        contentPadding = PaddingValues(
            horizontal = TvLayout.ScreenHorizontalPadding,
            vertical = TvLayout.ScreenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setup Guide & Known Limitations",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "How ButtonReMapper works safely without root or privileged permissions",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton(onClick = { onOpenAccessibilitySettings() }) {
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                        Text("Accessibility Settings")
                    }
                    TvActionButton(
                        onClick = onBack,
                        emphasized = true,
                        modifier = Modifier.focusRequester(backFocusRequester)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Text("Back")
                    }
                }
            }
        }

        item {
            InfoSectionCard(
                title = "1. Enabling the Accessibility Key Service",
                body = "Android requires you to grant accessibility access manually:\n" +
                    "• Select \"Open Accessibility Settings\" (or open TV Settings → Accessibility).\n" +
                    "• Find \"ButtonReMapper Key Service\" under Downloaded / Services.\n" +
                    "• Turn it On and confirm the system prompt, then press Back to return here."
            )
        }

        item {
            InfoSectionCard(
                title = "2. Manufacturer & Firmware Key Interception (Important)",
                body = "This app uses Android's standard AccessibilityService key-event filter. It can ONLY intercept remote keys that your TV's Android OS delivers to third-party accessibility services.\n" +
                    "• Many TVs and streaming boxes intercept Power, Voice Assistant / Mic, Home, TV Input, and branded streaming buttons (Netflix, Prime Video, Disney+, YouTube) in hardware or firmware before Android delivers them.\n" +
                    "• Always test each button in \"Test Remote Key\" first. If no event appears there, that button is unsupported on your device/firmware and cannot be remapped by a normal app."
            )
        }

        item {
            InfoSectionCard(
                title = "3. Key Identifiers & Firmware Updates",
                body = "• Mappings match Android KeyEvent key codes (for example, KEYCODE_BOOKMARK or KEYCODE_PROG_RED).\n" +
                    "• Depending on the remote's keylayout file, two different physical buttons could occasionally emit the same key code, and manufacturer firmware updates may alter key delivery or reset accessibility permissions."
            )
        }

        item {
            InfoSectionCard(
                title = "4. Privacy & Design Guarantees",
                body = "• Window-content inspection is disabled (canRetrieveWindowContent = false).\n" +
                    "• ButtonReMapper does not read screen text, capture screenshots, watch foreground app openings, or collect personal/device tracking data.\n" +
                    "• Mappings are stored locally on your device using Android DataStore."
            )
        }
    }
}

@Composable
private fun InfoSectionCard(
    title: String,
    body: String
) {
    TvSelectableCard(
        onClick = {},
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = TvTextPrimary.copy(alpha = 0.88f)
            )
        }
    }
}
