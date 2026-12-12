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


package com.example.buttonremapper.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

object TvLayout {
    val ScreenHorizontalPadding = 40.dp
    val ScreenVerticalPadding = 24.dp
}

@Composable
fun TvActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    destructive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.04f else 1.0f,
        label = "tv_button_scale"
    )
    val baseContainer = when {
        !enabled -> TvSurfaceElevated.copy(alpha = 0.45f)
        destructive -> TvErrorContainer
        emphasized -> TvPrimary
        else -> TvSurfaceElevated
    }
    val focusedContainer = when {
        !enabled -> baseContainer
        destructive -> TvError
        emphasized -> TvFocusRing
        else -> TvSurfaceFocused
    }
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) focusedContainer else baseContainer,
        label = "tv_button_bg"
    )
    val contentColor = when {
        !enabled -> TvTextSecondary.copy(alpha = 0.6f)
        emphasized -> TvOnPrimary
        else -> TvTextPrimary
    }
    val borderColor = when {
        isFocused && destructive -> TvTextPrimary
        isFocused -> TvFocusRing
        emphasized -> TvPrimary
        destructive -> TvError.copy(alpha = 0.7f)
        else -> TvBorderSubtle
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(if (isFocused) 3.dp else 1.5.dp, borderColor),
        tonalElevation = if (isFocused) 6.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun TvSelectableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = TvSurface,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.015f else 1.0f,
        label = "tv_card_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvSurfaceFocused
            selected -> TvPrimaryContainer.copy(alpha = 0.45f)
            else -> containerColor
        },
        label = "tv_card_bg"
    )
    val borderColor = when {
        isFocused -> TvFocusRing
        selected -> TvPrimary
        else -> TvBorderSubtle
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        contentColor = TvTextPrimary,
        border = BorderStroke(if (isFocused) 3.dp else 1.5.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    textColor: Color = TvTextPrimary,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(color = containerColor, shape = RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
