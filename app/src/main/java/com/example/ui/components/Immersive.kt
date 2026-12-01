package com.example.ui.components

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Full-screen play, like most games: the phone's navigation bar stays hidden until the player
 * swipes up from the bottom edge, and it slides away again on its own.
 */
fun Window.hideNavigationBar() {
    WindowCompat.getInsetsController(this, decorView).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.navigationBars())
    }
}

/** Pop-ups open in a window of their own; call this inside one so it doesn't bring the navigation bar back. */
@Composable
fun KeepBarsHidden() {
    val view = LocalView.current
    SideEffect {
        var v: Any? = view
        while (v != null && v !is DialogWindowProvider) v = (v as? android.view.View)?.parent
        (v as? DialogWindowProvider)?.window?.hideNavigationBar()
    }
}
