# Aris AI M1 — Device Test Report

Use this report with the M1 manual validation checklist before marking the floating shell device-validated. This file is a blank record template; no device results are implied.

## Test environment

- Test date (local): `YYYY-MM-DD`
- Device manufacturer/model:
- Android version / API level:
- One UI version (Samsung only):
- Screen size / resolution / density:
- Form factor: phone / tablet / foldable
- App version:
- APK source: GitHub Actions run URL:
- APK SHA-256:
- Tester:
- Fresh install or upgrade: fresh / upgrade
- Battery optimization state (record only; do not change unless the checklist calls for it):

## Result key

- `PASS`: observed behavior matches the expected result.
- `FAIL`: observed behavior differs; include reproducible steps.
- `BLOCKED`: test could not be run; state the missing permission, device, or prerequisite.
- `NOT RUN`: intentionally not attempted.

Do not mark a test PASS based only on CI or source inspection. CI verifies compilation and JVM/Robolectric tests, not WindowManager behavior on a physical device.

## Test results

| ID | Scenario | Result | Evidence / notes |
|---|---|---|---|
| M1-01 | First launch explains overlay permission before requesting it | NOT RUN | |
| M1-02 | Denying overlay permission does not start the service | NOT RUN | |
| M1-03 | Granting overlay permission and returning resumes only the pending user-requested start | NOT RUN | |
| M1-04 | Android 13+ notification denial requires an explicit continue choice | NOT RUN | |
| M1-05 | Compact launcher is visible while chat is hidden | NOT RUN | |
| M1-06 | Single tap expands the character without opening chat | NOT RUN | |
| M1-07 | Double-tap on expanded character opens chat | NOT RUN | |
| M1-08 | Double-tap closes chat and leaves the character visible | NOT RUN | |
| M1-09 | Dragging moves the character without triggering a tap/chat action | NOT RUN | |
| M1-10 | Character remains inside safe display area after drag and rotation | NOT RUN | |
| M1-11 | Chat input receives keyboard focus and close hides the keyboard | NOT RUN | |
| M1-12 | Notification stop action removes overlays and clears user opt-in | NOT RUN | |
| M1-13 | Revoking overlay permission removes the overlay and stops service | NOT RUN | |
| M1-14 | Ordinary process death restores only with prior opt-in and overlay permission | NOT RUN | |
| M1-15 | Force-stop is not bypassed | NOT RUN | |
| M1-16 | TalkBack can focus and activate the floating character | NOT RUN | |
| M1-17 | Diagnostics expose only allowlisted event codes and no conversation/key content | NOT RUN | |

## Failure record

For each FAIL or BLOCKED result, copy this section:

- Test ID:
- Result: FAIL / BLOCKED
- Exact steps:
  1.
  2.
  3.
- Expected:
- Observed:
- Android log excerpt (redact package-specific personal data, tokens, message text, and account identifiers):
- Does the issue reproduce after force-stopping and relaunching?:
- Related GitHub issue / PR:

## Completion criteria

M1 device validation is complete only when all required scenarios have PASS results on at least one target physical device. Record phone and tablet results separately when both form factors are in scope. A BLOCKED or NOT RUN result must remain visible; do not convert it to PASS based on assumptions.

Do not attach screenshots that expose private notifications, conversations, API keys, or other personal data. Never include Gemini API keys, saved memories, or full chat transcripts in this report.
