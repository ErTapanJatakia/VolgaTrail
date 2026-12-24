# VolgaTrail physical-device acceptance checklist

This checklist is for the installable **debug APK** produced by the GitHub Actions artifact named `VolgaTrail-physical-acceptance-debug`. It is suitable for functional, visual, offline, accessibility and compatibility acceptance. It is **not** the production-signed APK intended for RuStore.

## Before installing

- Download the APK from the successful `Build installable debug APK for physical acceptance` job in PR #15's latest successful Android CI run.
- Confirm the downloaded artifact is `app-debug.apk`.
- Remove any earlier VolgaTrail test build if Android reports a signature or package conflict.
- Keep the device offline during the offline-boundary portion of the test.

## Priority A — release-blocking physical checks

| Check | Expected result | Result |
|---|---|---|
| Fresh install | Installs as `com.volgatrail.app`; opens without crash | NOT TESTED |
| Cold-start splash | Native splash transitions cleanly to the branded Compose splash; logo is fully visible and not cropped | NOT TESTED |
| Splash interaction | Continue/tap dismisses; automatic dismissal remains smooth; no stuck overlay | NOT TESTED |
| Launcher icon | Adaptive icon looks balanced under the device/OEM launcher mask; no clipped emblem | NOT TESTED |
| System bars and cutouts | Status/navigation bars, display cutouts and gesture navigation do not cover content | NOT TESTED |
| Core trip workflow | Create, edit, view and delete a trip; verify itinerary and module data remain attached to the correct trip | NOT TESTED |
| Backup/restore | Export and restore plaintext and encrypted backups; wrong passphrase and malformed input fail safely without replacing existing data | NOT TESTED |
| Offline boundary | Airplane Mode enabled; app remains fully usable and makes no network-dependent requests | NOT TESTED |
| Process/lifecycle | Background, resume, rotate and recreate the activity; no lost or cross-trip data | NOT TESTED |

## Priority B — accessibility and responsive behaviour

| Check | Expected result | Result |
|---|---|---|
| TalkBack | Logical traversal order, meaningful labels, dialog announcements and no inaccessible actions | NOT TESTED |
| Large text | 200% system font scale; no clipped critical content or inaccessible actions | NOT TESTED |
| Compact display | Small phone viewport; dialogs, buttons and bottom actions remain reachable | NOT TESTED |
| Landscape/tablet | Layout adapts without overlap, hidden controls or excessive blank areas | NOT TESTED |
| Keyboard/IME | Next/Done actions work; keyboard does not obscure fields or save controls | NOT TESTED |
| Theme coverage | Check representative light/dark themes; text and controls remain legible | NOT TESTED |

## Device/API coverage

- Minimum supported Android: **API 24**.
- Current-device acceptance: test at least one Android **API 34/35** device.
- If available, test a second OEM launcher/device for adaptive icon masking and system-bar behaviour.
- Record device model, Android version/API, build artifact/run ID, test date, and any defect with a screenshot or screen recording.

## Defect severity

- **Blocker:** crash, data loss/corruption, cross-trip leakage, failed backup restore, inability to install/launch, or offline boundary violation.
- **High:** unusable/cropped splash, inaccessible primary actions, major system-bar overlap, or critical workflow failure.
- **Medium/Low:** cosmetic alignment, non-critical copy, or minor visual inconsistency.

## Acceptance boundary

Passing this checklist accepts the debug build's physical behaviour only. Production signing, signed-APK verification, final release-candidate testing, RuStore submission and publication remain separate gates. Do not upload or publish this debug APK.
