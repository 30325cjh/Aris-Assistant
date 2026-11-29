package com.arisassistant

import android.os.Bundle

/**
 * Preserves only the in-flight UI request while Android's overlay settings
 * screen is open. This is not the persisted service opt-in: the foreground
 * service still starts only after the user returns and the permission is
 * checked again.
 */
internal object OverlayPermissionStartState {
    private const val STATE_KEY = "com.arisassistant.pending_start_after_overlay"

    fun restore(savedInstanceState: Bundle?): Boolean =
        savedInstanceState?.getBoolean(STATE_KEY, false) ?: false

    fun save(outState: Bundle, pending: Boolean) {
        outState.putBoolean(STATE_KEY, pending)
    }
}
