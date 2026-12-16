package com.rajawalimotor.app

import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewParent
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/** Light dim behind dialogs so the dialog card stands out from the page (0f = none). */
internal const val DIALOG_DIM_AMOUNT = 0.35f

/**
 * Makes the hosting dialog window transparent and removes the dim backdrop
 * so rounded dialog surfaces show no rectangular background around them.
 * Call it once from inside any Dialog / AlertDialog content.
 */
@Composable
internal fun TransparentDialogWindow() {
    val view = LocalView.current
    SideEffect { applyTransparentDialogWindow(view) }
}

private fun applyTransparentDialogWindow(view: View) {
    // 1) Find the dialog Window by walking up the view tree, instead of
    //    assuming a fixed parent depth (a wrong guess silently does nothing).
    var window: Window? = (view as? DialogWindowProvider)?.window
    var node: ViewParent? = view.parent
    while (window == null && node != null) {
        window = (node as? DialogWindowProvider)?.window
        node = node.parent
    }
    window?.setBackgroundDrawableResource(android.R.color.transparent)
    window?.setDimAmount(DIALOG_DIM_AMOUNT)
    // 2) Independent of (1): the root view of a dialog is its decor view,
    //    whose background is the black window background from the theme.
    view.rootView?.setBackgroundColor(AndroidColor.TRANSPARENT)
}
