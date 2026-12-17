package com.notebookplush.ui

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsetsAnimation
import android.view.WindowInsetsController
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
 * The status and navigation bars' insets for full screen, held still while the system animates
 * any insets.
 *
 * In DeX, the floating keyboard coming or going briefly reports a status bar even though full
 * screen hides it, and a strip flashed open above the tabs. Whatever the window reports during
 * an inset animation is ignored; the margins catch up once the animation ends. Compose's insets
 * are read only to recompose when they move.
 */
@Composable
internal fun settledBarInsets(window: Window): WindowInsets {
    val animating = insetsAnimating(window)
    val density = LocalDensity.current
    WindowInsets.statusBars.getTop(density)
    WindowInsets.navigationBars.getBottom(density)
    val held = remember { arrayOfNulls<WindowInsets>(1) }
    held[0]?.let { if (animating) return it }
    val bars = ViewCompat.getRootWindowInsets(LocalView.current)
        ?.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
    return (if (bars == null) WindowInsets(0) else WindowInsets(bars.left, bars.top, bars.right, bars.bottom))
        .also { held[0] = it }
}

/**
 * Whether the system is animating any insets (keyboard, bars), from Android 11's animation
 * callbacks. They are set on the content frame, above Compose's own view, and pass every
 * animation on down so Compose still sees them.
 */
@Composable
private fun insetsAnimating(window: Window): Boolean {
    val running = remember { mutableStateListOf<Any>() }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) DisposableEffect(window) {
        val content = window.decorView.findViewById<View>(android.R.id.content)
        content.setWindowInsetsAnimationCallback(
            object : WindowInsetsAnimation.Callback(WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                // From onPrepare: the window may report the end state before the animation starts.
                override fun onPrepare(animation: WindowInsetsAnimation) { running += animation }
                override fun onProgress(insets: android.view.WindowInsets, animations: List<WindowInsetsAnimation>) = insets
                override fun onEnd(animation: WindowInsetsAnimation) { running -= animation }
            })
        onDispose {
            content.setWindowInsetsAnimationCallback(null)
            running.clear()
        }
    }
    return running.isNotEmpty()
}
