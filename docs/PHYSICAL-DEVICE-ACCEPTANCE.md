# VolgaTrail physical-device acceptance checklist

Core physical-device acceptance has been confirmed complete by the user, including the current branding, splash, launcher icon, layout/system-bar behaviour and device checks. Do not re-request those checks unless a new defect or materially changed build requires it. The debug APK remains a test artifact and is not suitable for RuStore distribution.

## Core physical-device acceptance

**COMPLETE — user confirmed.** The accepted core build's physical behaviour, branding, splash, icon, layout/system bars and device checks are closed.

## Specialised accessibility follow-up

| Check | Expected result | Result |
|---|---|---|
| TalkBack | Logical traversal order, meaningful labels, dialog announcements and no inaccessible actions | PENDING specialised assessment |
| Switch Access | Primary actions are discoverable and operable through switch scanning | PENDING specialised assessment |
| Android magnification | Magnified content remains navigable without obscuring essential actions | PENDING specialised assessment |
| Physical keyboard | Focus order, visible focus indicator, and activation work without touch | PENDING specialised assessment |
| Large text | 200% system font scale; no clipped critical content or inaccessible actions | Core layout acceptance complete; specialised review pending |
| Compact display | Small phone viewport; dialogs, buttons and bottom actions remain reachable | Core acceptance complete |
| Landscape/tablet | Layout adapts without overlap, hidden controls or excessive blank areas | Core acceptance complete |
| Keyboard/IME | Next/Done actions work; keyboard does not obscure fields or save controls | Core acceptance complete; physical keyboard traversal pending |
| Theme coverage | Check representative light/dark themes; text and controls remain legible | Core acceptance complete |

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

Core physical-device acceptance is complete by user confirmation. Specialised TalkBack, Switch Access, Android magnification and physical-keyboard focus traversal remain separately tracked. Production signing, signed-APK verification, final release-candidate audit, RuStore submission and publication remain separate gates. Do not upload or publish this debug APK.
