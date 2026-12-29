package com.arisassistant

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayGesturePolicyTest {
    @Test fun singleTapExpandsOnlyCompactLauncher() {
        assertEquals(OverlayGestureAction.EXPAND, resolveSingleTapAction(false, false))
        assertEquals(OverlayGestureAction.NONE, resolveSingleTapAction(true, false))
        assertEquals(OverlayGestureAction.NONE, resolveSingleTapAction(true, true))
    }

    @Test fun doubleTapExpandsCompactAndTogglesChatWhenExpanded() {
        assertEquals(OverlayGestureAction.EXPAND, resolveDoubleTapAction(false, false))
        assertEquals(OverlayGestureAction.OPEN_CHAT, resolveDoubleTapAction(true, false))
        assertEquals(OverlayGestureAction.CLOSE_CHAT, resolveDoubleTapAction(true, true))
    }

    @Test fun dragCancelsDoubleTapAction() {
        assertEquals(
            OverlayGestureAction.NONE,
            resolveDoubleTapCompletionAction(true, true, true, false)
        )
        assertEquals(
            OverlayGestureAction.OPEN_CHAT,
            resolveDoubleTapCompletionAction(true, false, true, false)
        )
    }

    @Test fun positionRemainsInsideDisplayEvenForOversizedWindow() {
        assertEquals(
            OverlayPosition(280, 520),
            clampOverlayPosition(900, 900, 400, 800, 120, 280)
        )
        assertEquals(
            OverlayPosition(0, 0),
            clampOverlayPosition(900, 900, 300, 200, 400, 300)
        )
    }
}
