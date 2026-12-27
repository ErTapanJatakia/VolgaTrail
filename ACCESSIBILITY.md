# VolgaTrail Accessibility Statement

**Last reviewed:** 27 December 2026  
**Application:** VolgaTrail for Android  
**Application ID:** com.volgatrail.app  
**Supported interface languages:** Russian (ru-RU) and English (en-IN)

## Our commitment

VolgaTrail aims to make travel planning usable by as many people as possible. Accessibility is considered in the app's interface, navigation, text presentation, colour, motion, touch targets, and responsive layouts.

The project uses **Web Content Accessibility Guidelines (WCAG) 2.2 Level AA as a design and engineering target** for relevant interface principles. This is a development target only. VolgaTrail has not been independently certified, and this statement does not claim that every screen or workflow fully conforms to WCAG 2.2 AA.

## Accessibility features

The current Android implementation includes:

- **Adjustable text size:** in-app text scaling from 50% to 200% in 5% steps, with a live preview and reset to the Android system setting.
- **High-contrast presentation:** an in-app high-contrast option, with core colour pairs designed to reach at least a 7:1 contrast ratio.
- **Reduced motion:** an in-app preference that works together with Android's system reduced-motion setting.
- **Enhanced focus outlines:** a more prominent visible focus ring for supported interactive elements.
- **Explicit status labels:** clearer status announcements for supported status indicators in Russian and English.
- **Screen-reader semantics:** accessible labels, roles, state descriptions, headings, and polite live-region announcements in implemented flows.
- **Touch target sizing:** primary controls are designed with touch targets of at least 48 dp where documented in the implementation.
- **Responsive layouts:** support for compact phones, larger text, landscape orientation, and tablet navigation/layout adaptations.
- **Local preferences:** accessibility settings are stored on the device and are not included in exported trip backups.

The app also provides a route from its Accessibility Statement and settings to Android's system accessibility settings.

## Assistive technology and testing status

Automated Android tests cover selected accessibility behaviours, including colour contrast, text-scale bounds, semantics, touch-target dimensions, localisation, and responsive layouts. Core physical-device acceptance has also been confirmed by the project owner.

Some specialised assessments remain separate and are not represented as complete by automated test results:

- End-to-end TalkBack walkthroughs across all destinations and modal dialogs in both languages.
- Switch Access operation and scanning order.
- Android system magnification on physical hardware.
- Full physical-keyboard and D-pad focus traversal.

These checks remain tracked in the [Accessibility Test Results](docs/ACCESSIBILITY-TEST-RESULTS.md). Automated test success does not substitute for manual assistive-technology evaluation.

## Known limitations

- Not every third-party Android surface, system picker, dialler, clipboard destination, or external app is controlled by VolgaTrail.
- Accessibility behaviour can vary by Android version, device manufacturer, enabled system services, and assistive-technology version.
- Specialised manual testing listed above is still pending.
- The WCAG 2.2 AA target is not an independent audit or certification.

## Feedback and accessibility support

If you encounter a barrier, please report it privately or through the repository's issue tracker if the report contains no personal or sensitive information:

https://github.com/ErTapanJatakia/VolgaTrail/issues

For a private accessibility enquiry, contact the publisher:

- Email: [tapan_ditu_17.20@outlook.com](mailto:tapan_ditu_17.20@outlook.com)
- Email (Russia): [ertapanjatakia@yandex.com](mailto:ertapanjatakia@yandex.com)

Please include:

- The screen or workflow where the barrier occurred.
- Your Android version and device model, if you are comfortable sharing them.
- The assistive technology and relevant settings involved.
- Steps to reproduce the issue.
- A screenshot or recording only after removing names, travel records, contact details, documents, and other sensitive information.

You do not need to provide medical information or disclose a disability to report an accessibility issue.

## Related documentation

- [Accessibility implementation record](docs/ACCESSIBILITY-IMPLEMENTATION.md)
- [Accessibility test results](docs/ACCESSIBILITY-TEST-RESULTS.md)
- [Privacy and data-flow disclosure](docs/PRIVACY-DATA-FLOW.md)
- [Security policy](SECURITY.md)
