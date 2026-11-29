package com.arisassistant

import android.os.Bundle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OverlayPermissionStartStateTest {
    @Test
    fun pendingStartSurvivesActivityStateRecreation() {
        val outState = Bundle()

        OverlayPermissionStartState.save(outState, pending = true)

        assertTrue(OverlayPermissionStartState.restore(outState))
    }

    @Test
    fun clearedPendingStartDoesNotResumeAfterRecreation() {
        val outState = Bundle()
        OverlayPermissionStartState.save(outState, pending = true)
        OverlayPermissionStartState.save(outState, pending = false)

        assertFalse(OverlayPermissionStartState.restore(outState))
    }

    @Test
    fun missingSavedStateNeverCreatesAnImplicitStartRequest() {
        assertFalse(OverlayPermissionStartState.restore(null))
        assertFalse(OverlayPermissionStartState.restore(Bundle()))
    }
}
