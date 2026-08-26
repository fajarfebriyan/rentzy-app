package com.rentzy.design.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration

/**
 * Clears focus (and hides the keyboard) when the user taps empty space — the app-wide
 * fallback for keypads with no "Done"/return key (e.g. the numeric pad).
 *
 * It watches the down on the Initial pass and then polls the gesture on the **Main** pass,
 * where child consumption is already visible, so it:
 *  - never consumes anything → a text field's own tap/long-press selection + paste toolbar
 *    and a scroll drag are left completely untouched, and
 *  - only dismisses on a genuine, stationary tap that no child claimed.
 *
 * Polling manually (instead of `waitForUpOrCancellation`) is what makes this fire reliably
 * *inside* a `verticalScroll`: the scrollable no longer swallows the tap as a cancellation.
 */
fun Modifier.dismissKeyboardOnTap(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var moved = false
            var claimedByChild = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((change.position - down.position).getDistance() > touchSlop) moved = true
                if (change.isConsumed) claimedByChild = true
                if (!change.pressed) break
            }
            if (!moved && !claimedByChild) {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
    }
}
