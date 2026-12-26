# Sharing a VolgaTrail itinerary

From a trip's detail screen, use **Share** to open Android's Sharesheet or **Copy** to place the itinerary text on the system clipboard.

The exported text is bilingual according to the app's language preference and contains the trip name, destination, dates, planned stops, dated itinerary events and transport routes/timing. Events and transport segments are sorted chronologically.

## Privacy by design

The share formatter deliberately omits free-form trip notes, event and transport notes, booking references, accommodation details, travel-document metadata, emergency contacts and phone numbers, budget data, and expenses. It also sanitizes embedded line breaks and control characters in single-line fields.

The app does not upload or transmit anything itself. Android displays the Sharesheet only after the user taps Share; the user chooses the receiving app. Copy writes the generated text to the local Android clipboard. No new permission, network access, account, server, analytics SDK or third-party library is introduced.

Review the generated text before sending it to another person or app. Destination names, dates, stops, event titles/locations and transport route/timing can still reveal travel plans.


## Emergency contact dialer handoff

Each saved emergency contact now has an **Open in dialer** action. It launches Android with an `ACTION_DIAL` intent and the saved phone number prefilled. It does not place a call automatically and does not request `CALL_PHONE` or any other new permission; the user reviews the number and taps Call in the phone app. The existing copy-number action remains available.
