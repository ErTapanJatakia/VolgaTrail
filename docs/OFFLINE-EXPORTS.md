# Offline export formats

VolgaTrail offers two device-mediated export actions. Both are generated locally; no account, server, analytics SDK, or network permission is involved.

## Itinerary calendar (RFC 5545)

The Itinerary module exposes **Calendar / Календарь** when at least one event exists. It generates an RFC 5545 \`VCALENDAR\` payload and opens the Android Sharesheet with MIME type \`text/calendar\`.

Included fields:
- Event title, date, optional start/end times, and optional location.
- Stable opaque event UID and UTC export timestamp.
- Events are filtered to the currently selected trip and sorted chronologically.
- Events without a start time are represented as all-day events.

Excluded fields:
- Free-form event and trip notes.
- Transport segments, booking references, accommodation records, travel documents, contacts, budgets, and expenses.
- Internal database identifiers are not emitted; event UIDs are derived from a one-way SHA-256 digest.

Times are intentionally floating local times because the app does not store an IANA time-zone identifier. Calendar consumers interpret them in their configured local time zone. The app does not silently guess a destination time zone.

## Packing-list sharing

The Packing screen exposes **Share / Поделиться** when the checklist contains items. The generated plain-text checklist includes:
- Item labels and packed/unpacked state.
- A packed count summary.
- Optional language-specific headings.

Internal row IDs and unrelated trip information are excluded. Line breaks and control characters in labels are normalised to prevent injected lines.

## Privacy and platform handoff

Both actions pass content to Android's user-mediated Sharesheet. The user chooses the receiving app and confirms any further action. VolgaTrail does not automatically transmit content. Review the actual receiving application's behaviour before sharing sensitive trip information.

## Verification

- \`OfflineExportFormatterTest\` covers calendar ownership filtering, ordering, escaping, all-day/timed events, UTF-8 line folding, private-note exclusion, bilingual packing labels, sanitisation, and empty lists.
- \`ComposeUiAcceptanceTest\` verifies both UI entry points launch the Android Sharesheet with the expected MIME type and payload.
- Automated tests are JVM/Robolectric coverage; receiving-app compatibility still requires focused physical-device testing.
