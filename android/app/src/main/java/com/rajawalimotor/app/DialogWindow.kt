package com.rajawalimotor.app

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/** 0f = no darkened backdrop behind dialogs, only the dialog itself. */
internal const val DIALOG_DIM_AMOUNT = 0f

/**
 * Makes the hosting dialog window transparent and removes the dim backdrop
 * so rounded dialog surfaces show no rectangular background around them.
 * Call it once from inside any Dialog / AlertDialog content.
 */
@Composable
internal fun TransparentDialogWindow() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window
        ?: (view as? DialogWindowProvider)?.window
    SideEffect {
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        window?.setDimAmount(DIALOG_DIM_AMOUNT)
        window?.decorView?.setBackgroundColor(AndroidColor.TRANSPARENT)
    }
}
