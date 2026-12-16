package com.rajawalimotor.app.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * App-wide card and dialog surfaces. Files import these instead of the
 * Material 3 versions, so every card and dialog gets the same treatment:
 * an adaptive surface color (light/dark) and a soft elevation. Cards also
 * get a thin adaptive outline so they read as cards against the page
 * (pass `border = null` to opt out); dialogs intentionally have NO edge
 * color at all - only their adaptive surface color.
 */
@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = RajawaliShapes.card,
    colors: CardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation: CardElevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.material3.Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        content = content
    )
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = RajawaliShapes.prominentCard,
    // Retained for call-site compatibility; dialogs always use the inverted
    // adaptive surface below (white in dark mode, near-black in light mode).
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    properties: DialogProperties = DialogProperties()
) {
    // Dialogs invert the app theme (see RajawaliInvertedDialogTheme): the
    // surface is purely adaptive-inverted with NO extra edge/border color
    // drawn around the dialog card, and content colors follow the inverted
    // palette so text stays readable on the inverted surface.
    RajawaliInvertedDialogTheme {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            title = title,
            text = text,
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            properties = properties
        )
    }
}
