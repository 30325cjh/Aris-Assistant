package com.arisassistant

internal enum class OverlayGestureAction { NONE, EXPAND, OPEN_CHAT, CLOSE_CHAT }

internal data class OverlayPosition(val x: Int, val y: Int)

internal fun resolveSingleTapAction(expanded: Boolean, chatOpen: Boolean): OverlayGestureAction =
    if (!expanded && !chatOpen) OverlayGestureAction.EXPAND else OverlayGestureAction.NONE

internal fun resolveDoubleTapAction(expanded: Boolean, chatOpen: Boolean): OverlayGestureAction =
    when {
        !expanded -> OverlayGestureAction.EXPAND
        chatOpen -> OverlayGestureAction.CLOSE_CHAT
        else -> OverlayGestureAction.OPEN_CHAT
    }

internal fun resolveDoubleTapCompletionAction(
    doubleTapDetected: Boolean,
    dragged: Boolean,
    expanded: Boolean,
    chatOpen: Boolean
): OverlayGestureAction =
    if (!doubleTapDetected || dragged) OverlayGestureAction.NONE
    else resolveDoubleTapAction(expanded, chatOpen)

/** WindowManager x is measured inward from the right edge for TOP|END gravity. */
internal fun clampOverlayPosition(
    x: Int,
    y: Int,
    screenWidth: Int,
    screenHeight: Int,
    windowWidth: Int,
    windowHeight: Int
): OverlayPosition {
    val maxX = (screenWidth - windowWidth).coerceAtLeast(0)
    val maxY = (screenHeight - windowHeight).coerceAtLeast(0)
    return OverlayPosition(x.coerceIn(0, maxX), y.coerceIn(0, maxY))
}
