package com.arisassistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingServiceConsentStopPolicyTest {
    @Test
    fun successfulOptOutRequestsStopWithoutFailureDiagnostic() {
        val events = mutableListOf<String>()

        val cleared = clearConsentThenStop(
            clearConsent = { events += "clear"; true },
            stop = { events += "stop" },
            recordClearFailure = { events += "diagnostic" }
        )

        assertTrue(cleared)
        assertEquals(listOf("clear", "stop"), events)
    }

    @Test
    fun failedOptOutStillRequestsStopBeforeRecordingFailure() {
        val events = mutableListOf<String>()

        val cleared = clearConsentThenStop(
            clearConsent = { events += "clear"; false },
            stop = { events += "stop" },
            recordClearFailure = { events += "diagnostic" }
        )

        assertFalse(cleared)
        assertEquals(listOf("clear", "stop", "diagnostic"), events)
    }

    @Test
    fun throwingOptOutWriteStillRequestsStopAndRecordsFailure() {
        val events = mutableListOf<String>()

        val cleared = clearConsentThenStop(
            clearConsent = {
                events += "clear"
                throw IllegalStateException("preference commit failed")
            },
            stop = { events += "stop" },
            recordClearFailure = { events += "diagnostic" }
        )

        assertFalse(cleared)
        assertEquals(listOf("clear", "stop", "diagnostic"), events)
    }

    @Test
    fun diagnosticFailureCannotPreventStopRequest() {
        val events = mutableListOf<String>()

        val cleared = clearConsentThenStop(
            clearConsent = { events += "clear"; false },
            stop = { events += "stop" },
            recordClearFailure = {
                events += "diagnostic"
                throw IllegalStateException("diagnostic storage unavailable")
            }
        )

        assertFalse(cleared)
        assertEquals(listOf("clear", "stop", "diagnostic"), events)
    }
}
