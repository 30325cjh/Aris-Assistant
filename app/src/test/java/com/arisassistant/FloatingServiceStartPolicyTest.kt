package com.arisassistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingServiceStartPolicyTest {
    private val startAction = "com.arisassistant.action.START_OVERLAY"
    private val stopAction = "com.arisassistant.action.STOP_OVERLAY"

    @Test
    fun explicitStartIsAcceptedOnlyAsTheUserInitiatedCommand() {
        assertEquals(
            FloatingServiceStartDecision.START,
            resolveFloatingServiceStartDecision(
                action = startAction,
                startAction = startAction,
                stopAction = stopAction,
                userEnabled = false
            )
        )
    }

    @Test
    fun explicitStopOverridesPreviouslySavedOptIn() {
        assertEquals(
            FloatingServiceStartDecision.STOP,
            resolveFloatingServiceStartDecision(
                action = stopAction,
                startAction = startAction,
                stopAction = stopAction,
                userEnabled = true
            )
        )
    }

    @Test
    fun nullIntentRestartsOnlyWhenTheUserPreviouslyEnabledTheAssistant() {
        assertEquals(
            FloatingServiceStartDecision.START,
            resolveFloatingServiceStartDecision(
                action = null,
                startAction = startAction,
                stopAction = stopAction,
                userEnabled = true
            )
        )
        assertEquals(
            FloatingServiceStartDecision.STOP,
            resolveFloatingServiceStartDecision(
                action = null,
                startAction = startAction,
                stopAction = stopAction,
                userEnabled = false
            )
        )
    }

    @Test
    fun unknownCommandsNeverStartTheFloatingService() {
        assertEquals(
            FloatingServiceStartDecision.STOP,
            resolveFloatingServiceStartDecision(
                action = "com.arisassistant.action.UNKNOWN",
                startAction = startAction,
                stopAction = stopAction,
                userEnabled = true
            )
        )
    }
    @Test
    fun foregroundPromotionHappensBeforeConsentPersistence() {
        val events = mutableListOf<String>()

        val persisted = promoteForegroundBeforeConsent(
            promoteForeground = { events += "foreground" },
            persistConsent = {
                events += "consent"
                true
            }
        )

        assertTrue(persisted)
        assertEquals(listOf("foreground", "consent"), events)
    }

    @Test
    fun failedForegroundPromotionDoesNotPersistConsent() {
        var consentWasPersisted = false

        try {
            promoteForegroundBeforeConsent(
                promoteForeground = { throw IllegalStateException("foreground promotion failed") },
                persistConsent = {
                    consentWasPersisted = true
                    true
                }
            )
        } catch (_: IllegalStateException) {
            // Expected: the caller handles the Android foreground-start failure.
        }

        assertFalse(consentWasPersisted)
    }

    @Test
    fun consentPersistenceFailureIsReturnedOnlyAfterForegroundPromotion() {
        val events = mutableListOf<String>()

        val persisted = promoteForegroundBeforeConsent(
            promoteForeground = { events += "foreground" },
            persistConsent = {
                events += "consent"
                false
            }
        )

        assertFalse(persisted)
        assertEquals(listOf("foreground", "consent"), events)
    }



    @Test
    fun explicitStartDoesNotReadPersistedConsent() {
        var promoted = false
        var consentRead = false

        val enabled = readConsentForStickyRestart(
            action = startAction,
            promoteForeground = { promoted = true },
            readConsent = { consentRead = true; true }
        )

        assertFalse(enabled)
        assertFalse(promoted)
        assertFalse(consentRead)
    }

    @Test
    fun stopAndUnknownCommandsDoNotReadPersistedConsent() {
        listOf(stopAction, "com.arisassistant.action.UNKNOWN").forEach { action ->
            var promoted = false
            var consentRead = false

            val enabled = readConsentForStickyRestart(
                action = action,
                promoteForeground = { promoted = true },
                readConsent = { consentRead = true; true }
            )

            assertFalse(enabled)
            assertFalse(promoted)
            assertFalse(consentRead)
        }
    }

    @Test
    fun stickyRestartPromotesBeforeReadingPersistedConsent() {
        val events = mutableListOf<String>()

        val enabled = promoteBeforeStickyConsentRead(
            promoteForeground = { events += "foreground" },
            readConsent = {
                events += "consent-read"
                true
            }
        )

        assertTrue(enabled)
        assertEquals(listOf("foreground", "consent-read"), events)
    }

    @Test
    fun failedStickyPromotionPreventsConsentRead() {
        var consentWasRead = false

        try {
            promoteBeforeStickyConsentRead(
                promoteForeground = { throw IllegalStateException("promotion failed") },
                readConsent = {
                    consentWasRead = true
                    true
                }
            )
        } catch (_: IllegalStateException) {
            // The service handles foreground promotion failure and stops.
        }

        assertFalse(consentWasRead)
    }

    @Test
    fun specialUseForegroundTypeIsPassedOnAndroid14AndLaterOnly() {
        assertFalse(shouldPassSpecialUseForegroundServiceType(26))
        assertFalse(shouldPassSpecialUseForegroundServiceType(33))
        assertTrue(shouldPassSpecialUseForegroundServiceType(34))
        assertTrue(shouldPassSpecialUseForegroundServiceType(35))
    }

    @Test
    fun rejectedStickyRestartPromotesBeforeDiagnosticWrites() {
        val events = mutableListOf<String>()

        promoteBeforeRejectedStartDiagnostics(
            shouldPromote = true,
            promoteForeground = { events += "foreground" },
            recordRejection = { events += "diagnostics" }
        )

        assertEquals(listOf("foreground", "diagnostics"), events)
    }

    @Test
    fun rejectedStickyRestartStillRecordsRejectionWhenPromotionFails() {
        val events = mutableListOf<String>()

        promoteBeforeRejectedStartDiagnostics(
            shouldPromote = true,
            promoteForeground = {
                events += "foreground"
                throw IllegalStateException("promotion denied")
            },
            recordRejection = { events += "diagnostics" }
        )

        assertEquals(listOf("foreground", "diagnostics"), events)
    }

    @Test
    fun rejectedNonStickyCommandDoesNotPromoteBeforeDiagnostics() {
        val events = mutableListOf<String>()

        promoteBeforeRejectedStartDiagnostics(
            shouldPromote = false,
            promoteForeground = { events += "foreground" },
            recordRejection = { events += "diagnostics" }
        )

        assertEquals(listOf("diagnostics"), events)
    }
}
