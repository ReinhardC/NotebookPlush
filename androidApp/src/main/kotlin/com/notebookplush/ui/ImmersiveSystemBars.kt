package com.notebookplush.ui

import android.os.Build
import android.view.Window
import android.view.WindowInsetsController
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Window-scoped full screen: edge swipes reveal bars, disposal restores them. */
@Composable
internal fun ImmersiveSystemBars(window: Window) {
    val view = LocalView.current
    if (Build.VERSION.SDK_INT >= 35) {
        DisposableEffect(window) {
            // DeX's grey caption belongs to the activity window, even when a dialog has focus.
            val controller = window.insetsController
            val transparentCaption = WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            val previousCaption = (controller?.systemBarsAppearance ?: 0) and transparentCaption
            controller?.setSystemBarsAppearance(transparentCaption, transparentCaption)
            onDispose { controller?.setSystemBarsAppearance(previousCaption, transparentCaption) }
        }
    }
    DisposableEffect(window, view) {
        val controller = WindowInsetsControllerCompat(window, view)
        val previousBehavior = controller.systemBarsBehavior
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = previousBehavior
        }
    }
}

/**
 * The status and navigation bars' insets as the window last settled them.
 *
 * Compose moves every inset along with a keyboard animation, using the in-between values the
 * system sends. In DeX those briefly include a status bar even while full screen hides it, so a
 * strip flashed open above the tabs whenever the floating keyboard came or went. The window's
 * own insets only change once things settle; Compose's are read just to recompose when they move.
 */
@Composable
internal fun settledBarInsets(): WindowInsets {
    val density = LocalDensity.current
    WindowInsets.statusBars.getTop(density)
    WindowInsets.navigationBars.getBottom(density)
    val bars = ViewCompat.getRootWindowInsets(LocalView.current)
        ?.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        ?: return WindowInsets(0)
    return WindowInsets(bars.left, bars.top, bars.right, bars.bottom)
}
