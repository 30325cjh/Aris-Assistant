# Aris AI M1 — Manual Device Validation Checklist

Status: Test plan only; no physical-device results are implied.
Baseline: `feature/aris-ai-sse-event-boundaries`
Purpose: Verify the approved M1 floating-shell acceptance criteria on real Android devices before calling M1 device-validated.

## Test environment record

For each run, record:

- Device manufacturer and model
- Android version and security patch level
- Manufacturer UI version (for Samsung, One UI version)
- App version and Git commit SHA
- Whether the app was installed fresh or upgraded
- Test date and pass/fail/not-run for every case

Do not include API keys, message contents, notification contents, account identifiers, or other private data in screenshots or logs.

## A. First launch and permission flow

- [ ] Fresh install shows the overlay-permission explanation.
- [ ] Choosing “Later” does not open system settings or start the service.
- [ ] Choosing permission settings opens the system overlay-permission page for this app.
- [ ] Returning without granting permission does not start the foreground service.
- [ ] Granting permission and returning resumes the pending, explicitly requested start flow.
- [ ] If Android recreates the activity while settings is open, the pending UI request is restored without persisting service consent prematurely.
- [ ] Notification permission is explained and requested on Android 13+.
- [ ] Denying notification permission presents the documented choice; it does not silently bypass overlay permission or start without an explicit user decision.
- [ ] Starting from the app while visible creates the foreground service and its ongoing notification where Android permits it.

## B. Floating launcher and character gestures

- [ ] The initial launcher appears without opening chat.
- [ ] A short single tap expands the character placeholder only.
- [ ] The chat panel remains hidden after expansion.
- [ ] A double-tap on the expanded character opens chat.
- [ ] A second double-tap closes chat and returns to the expanded character-only state.
- [ ] A drag moves the launcher/character without triggering expansion or chat.
- [ ] A drag that begins during the second tap of a potential double-tap does not trigger chat.
- [ ] The final position is retained after lifting the finger.
- [ ] A cancelled gesture retains the last safe position and does not trigger a tap action.
- [ ] Repeated taps and drags near each screen edge do not place the touch target permanently off-screen.
- [ ] Rotation, multi-window changes (where supported), and display-size changes keep the overlay within the usable display area.

## C. Chat and window lifecycle

- [ ] Chat accepts touch and text input while unrelated areas outside the panel remain usable.
- [ ] The keyboard opens after the chat panel is attached.
- [ ] Closing chat hides the keyboard and removes the chat window.
- [ ] Stopping the assistant removes both chat and character windows.
- [ ] Reopening the assistant does not create duplicate overlay windows.
- [ ] Repeated start/stop cycles do not crash or leave an orphan notification.
- [ ] Conversation and memory management can be opened from the chat panel and returns without leaving duplicate overlays.

## D. Permission revocation and service failure

- [ ] Revoking “Display over other apps” while the service is running causes overlays to be removed.
- [ ] Permission revocation clears the saved user-enabled consent; a later sticky restart must not recreate the overlay.
- [ ] Starting with overlay permission absent fails closed and reports the issue.
- [ ] A foreground-start rejection or overlay-attach failure requests cleanup and does not leave an interactive orphan view.
- [ ] A diagnostic-storage failure does not prevent stop/cleanup behavior.
- [ ] Explicit stop from the app removes the overlay and clears the opt-in.
- [ ] Explicit stop from the ongoing notification removes the overlay and clears the opt-in.

## E. Process and OS lifecycle

- [ ] Backgrounding the app while the user-enabled service is active does not unexpectedly remove the overlay.
- [ ] Returning to the launcher activity reports the actual permission/service state rather than assuming it.
- [ ] Ordinary process recreation follows the documented sticky-restart policy only when saved user consent is valid.
- [ ] Android Settings “Force stop” is not treated as recoverable; no claim is made that the assistant can bypass force-stop.
- [ ] Reboot behavior matches the explicit product policy; no automatic boot receiver or background-start bypass is assumed.

## F. Accessibility and usability

- [ ] Launcher and chat controls have readable contrast at default and enlarged font sizes.
- [ ] Controls remain reachable with display scaling enabled.
- [ ] Touch targets are usable without accidental adjacent actions.
- [ ] The ongoing notification has a clear app identity and a working Stop action.
- [ ] The overlay does not obscure critical system navigation or permission prompts.

## Result summary

Only mark M1 device validation complete after all applicable cases pass on at least one target Samsung One UI device and one non-Samsung Android device, with failures documented and retested.

| Device / OS | App commit | Pass | Fail | Not run | Notes |
|---|---|---:|---:|---:|---|
| _Record actual device_ | _Record SHA_ |  |  |  |  |

This document is a test plan. It does not assert that any physical-device test has been performed.
