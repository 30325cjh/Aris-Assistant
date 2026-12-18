package com.arisassistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingServiceConsentTeardownTest {
    @Test
    fun stopIsRequestedWhenPersistingConsentClearThrows() {
        var stopRequested = false
        var failureRecorded = false

        val cleared = clearConsentThenStop(
            clearConsent = { throw IllegalStateException("storage unavailable") },
            stop = { stopRequested = true },
            recordClearFailure = { failureRecorded = true }
        )

        assertFalse(cleared)
        assertTrue("service teardown must be requested even when opt-out persistence fails", stopRequested)
        assertTrue("the failed opt-out write should be diagnosed", failureRecorded)
    }

    @Test
    fun diagnosticFailureCannotPreventStopOrEscapeTeardown() {
        var stopRequested = false

        val cleared = clearConsentThenStop(
            clearConsent = { false },
            stop = { stopRequested = true },
            recordClearFailure = { throw IllegalStateException("diagnostics unavailable") }
        )

        assertFalse(cleared)
        assertTrue("diagnostics are best-effort and must not block teardown", stopRequested)
    }

    @Test
    fun successfulConsentClearStillRequestsStop() {
        var stopRequested = false
        var failureRecorded = false

        val cleared = clearConsentThenStop(
            clearConsent = { true },
            stop = { stopRequested = true },
            recordClearFailure = { failureRecorded = true }
        )

        assertTrue(cleared)
        assertTrue(stopRequested)
        assertFalse(failureRecorded)
    }
}
