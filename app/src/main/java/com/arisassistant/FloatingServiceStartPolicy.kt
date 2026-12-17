package com.arisassistant

/**
 * Decides whether the floating foreground service may run.
 *
 * An explicit start is always user initiated. A null intent is only the
 * system's sticky restart after ordinary process death, and is accepted only
 * while the persisted user opt-in remains true. Stop and unknown commands
 * never start the overlay.
 */
internal enum class FloatingServiceStartDecision {
    START,
    STOP
}

internal fun resolveFloatingServiceStartDecision(
    action: String?,
    startAction: String,
    stopAction: String,
    userEnabled: Boolean
): FloatingServiceStartDecision = when {
    action == stopAction -> FloatingServiceStartDecision.STOP
    action == startAction -> FloatingServiceStartDecision.START
    action == null && userEnabled -> FloatingServiceStartDecision.START
    else -> FloatingServiceStartDecision.STOP
}

/**
 * Enforces Android's foreground-start deadline before any synchronous
 * persistence that could delay startup. If promotion throws, consent is not
 * written; if persistence fails, the caller must stop the service.
 */
internal fun promoteForegroundBeforeConsent(
    promoteForeground: () -> Unit,
    persistConsent: () -> Boolean
): Boolean {
    promoteForeground()
    return persistConsent()
}

/**
 * Sticky service restarts must settle Android's foreground-start deadline
 * before reading persisted user consent. A failed promotion prevents the
 * preference read and is handled by the service's normal fail-closed path.
 */
internal fun promoteBeforeStickyConsentRead(
    promoteForeground: () -> Unit,
    readConsent: () -> Boolean
): Boolean {
    promoteForeground()
    return readConsent()
}

/**
 * Only a null-intent system sticky restart may consult persisted consent.
 * Explicit start is already user initiated; stop and unknown commands must
 * be rejected without touching storage.
 */
internal fun readConsentForStickyRestart(
    action: String?,
    promoteForeground: () -> Unit,
    readConsent: () -> Boolean
): Boolean {
    if (action != null) return false
    return promoteBeforeStickyConsentRead(promoteForeground, readConsent)
}

/**
 * Android 14 (API 34) requires the foreground-service type to be supplied
 * when promoting a service. Aris declares specialUse in its manifest.
 */
internal fun shouldPassSpecialUseForegroundServiceType(apiLevel: Int): Boolean =
    apiLevel >= 34

/**
 * A rejected null-intent sticky restart may still need to settle Android's
 * foreground-start deadline. Promote before synchronous diagnostic commits;
 * then record the rejection so the caller can clear consent and stop.
 *
 * Promotion failures are intentionally swallowed here because a rejected
 * restart is never allowed to attach an overlay and the caller stops it next.
 */
internal fun promoteBeforeRejectedStartDiagnostics(
    shouldPromote: Boolean,
    promoteForeground: () -> Unit,
    recordRejection: () -> Unit
) {
    if (shouldPromote) {
        try {
            promoteForeground()
        } catch (_: SecurityException) {
            // The caller immediately clears consent and stops the service.
        } catch (_: IllegalStateException) {
            // The caller immediately clears consent and stops the service.
        }
    }
    recordRejection()
}

/**
 * Attempt to persist the user's opt-out, request teardown regardless of the
 * storage result, and report a failed write only after teardown was requested.
 * A diagnostic failure must never prevent the stop action.
 */
internal fun clearConsentThenStop(
    clearConsent: () -> Boolean,
    stop: () -> Unit,
    recordClearFailure: () -> Unit
): Boolean {
    val cleared = try {
        clearConsent()
    } catch (_: Exception) {
        false
    }

    try {
        stop()
    } finally {
        if (!cleared) {
            try {
                recordClearFailure()
            } catch (_: Exception) {
                // Teardown has already been requested; diagnostics are best effort.
            }
        }
    }
    return cleared
}
