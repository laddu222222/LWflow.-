package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Enforces strict multi-stage system back navigation while the soft keyboard (IME) is open:
 * 1. First back drag/press dismisses the keyboard and clears focus without closing the sheet or screen.
 * 2. Second back drag/press falls through to the active modal bottom sheet, drawer, or in-screen overlay.
 * 3. Third back drag/press navigates back to the previous screen.
 *
 * Re-registers at the top of the nearest [LocalOnBackPressedDispatcherOwner] stack whenever the
 * keyboard transitions to visible so it always takes precedence over screen-level `BackHandler`s.
 * Place once at the app root (for all tabs and screens) and once inside each `ModalBottomSheet`
 * (which hosts its own Android dialog window and back dispatcher).
 */
@Composable
fun ImeFirstBackHandler(enabled: Boolean = true) {
  val dispatcherOwner = LocalOnBackPressedDispatcherOwner.current
  val view = LocalView.current
  val density = LocalDensity.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val composeImeBottom = WindowInsets.ime.getBottom(density)
  val imeVisible = enabled && composeImeBottom > 0

  // Clear lingered focus once the IME finishes closing (including when dismissed directly by the OS)
  var wasImeVisible by remember { mutableStateOf(false) }
  LaunchedEffect(imeVisible) {
    if (wasImeVisible && !imeVisible) {
      focusManager.clearFocus(force = false)
    }
    wasImeVisible = imeVisible
  }

  DisposableEffect(dispatcherOwner, view, imeVisible) {
    val dispatcher = dispatcherOwner?.onBackPressedDispatcher
    if (dispatcher == null || !imeVisible) {
      onDispose {}
    } else {
      val callback =
        object : OnBackPressedCallback(true) {
          override fun handleOnBackPressed() {
            val rootInsets = ViewCompat.getRootWindowInsets(view)
            val platformImeVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) ?: true
            if (platformImeVisible) {
              focusManager.clearFocus(force = true)
              keyboardController?.hide()
              view.findHostWindow()?.let { hostWindow ->
                WindowCompat.getInsetsController(hostWindow, view).hide(WindowInsetsCompat.Type.ime())
              }
            } else {
              // Keyboard already closed before this callback ran; hand off seamlessly to the next handler
              isEnabled = false
              dispatcher.onBackPressed()
            }
          }
        }
      dispatcher.addCallback(callback)
      onDispose {
        callback.remove()
      }
    }
  }
}

private fun android.view.View.findHostWindow(): Window? {
  var currentParent = parent
  while (currentParent != null) {
    if (currentParent is DialogWindowProvider) return currentParent.window
    currentParent = currentParent.parent
  }
  return context.findActivityWindow()
}

private fun Context.findActivityWindow(): Window? {
  var ctx: Context? = this
  while (ctx is ContextWrapper) {
    if (ctx is Activity) return ctx.window
    ctx = ctx.baseContext
  }
  return (ctx as? Activity)?.window
}
