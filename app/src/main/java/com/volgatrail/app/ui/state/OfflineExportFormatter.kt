package com.volgatrail.app.ui.state

import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.PackingItem
import com.volgatrail.app.Trip
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Produces an RFC 5545 calendar that can be imported into a device calendar.
 *
 * Events are exported only when they belong to [trip]. Private notes and all unrelated
 * trip modules are deliberately excluded. Times are floating local times because VolgaTrail
 * does not store an event time-zone identifier.
 */
fun formatTripCalendarIcs(
    trip: Trip,
    events: List<ItineraryEvent>,
    english: Boolean,
    dtstampUtc: String = Instant.now().toString()
): String {
    val stamp = runCatching {
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC)
            .format(Instant.parse(dtstampUtc))
    }.getOrElse {
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC)
            .format(Instant.now())
    }

    val safeEvents = events
        .filter { it.tripId == trip.id && isValidIsoDate(it.date) }
        .sortedWith(compareBy<ItineraryEvent>({ it.date }, { it.startTime.ifBlank { "99:99" } }, { it.position }, { it.id }))

    return buildString {
        appendIcsLine("BEGIN:VCALENDAR")
        appendIcsLine("VERSION:2.0")
        appendIcsLine("PRODID:-//VolgaTrail//Offline Trip Calendar//EN")
        appendIcsLine("CALSCALE:GREGORIAN")
        appendIcsLine("METHOD:PUBLISH")
        appendIcsLine("X-WR-CALNAME:" + icsEscape(trip.name.ifBlank {
            if (english) "VolgaTrail itinerary" else "Маршрут VolgaTrail"
        }))
        safeEvents.forEach { event ->
            appendIcsLine("BEGIN:VEVENT")
            appendIcsLine("UID:" + stableEventUid(trip.id, event.id))
            appendIcsLine("DTSTAMP:$stamp")
            appendIcsLine("SUMMARY:" + icsEscape(event.title))
            if (event.location.isNotBlank()) {
                appendIcsLine("LOCATION:" + icsEscape(event.location))
            }
            val start = event.startTime.takeIf(::isValidTime)
            if (start == null) {
                appendIcsLine("DTSTART;VALUE=DATE:" + event.date.replace("-", ""))
            } else {
                appendIcsLine("DTSTART:" + event.date.replace("-", "") + "T" + start.replace(":", "") + "00")
                val end = event.endTime.takeIf(::isValidTime)
                if (end != null && end >= start) {
                    appendIcsLine("DTEND:" + event.date.replace("-", "") + "T" + end.replace(":", "") + "00")
                }
            }
            appendIcsLine("END:VEVENT")
        }
        appendIcsLine("END:VCALENDAR")
    }
}

/** Plain-text checklist export. No internal IDs or other trip data are included. */
fun formatPackingListForSharing(
    items: List<PackingItem>,
    english: Boolean,
    title: String? = null
): String = buildString {
    val safeTitle = title.orEmpty().shareSafeExportLine()
    appendLine(
        if (english) {
            if (safeTitle.isBlank()) "VolgaTrail · Packing list" else "VolgaTrail · Packing list — $safeTitle"
        } else {
            if (safeTitle.isBlank()) "VolgaTrail · Список вещей" else "VolgaTrail · Список вещей — $safeTitle"
        }
    )
    appendLine()
    items.forEach { item ->
        val label = item.label.shareSafeExportLine()
        if (label.isNotBlank()) appendLine((if (item.packed) "[x] " else "[ ] ") + label)
    }
    appendLine()
    append(
        if (english) {
            "Packed: ${items.count { it.packed }} of ${items.size}"
        } else {
            "Собрано: ${items.count { it.packed }} из ${items.size}"
        }
    )
}

private fun stableEventUid(tripId: Long, eventId: Long): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("VolgaTrail:$tripId:$eventId".toByteArray(Charsets.UTF_8))
    val token = digest.take(16).joinToString("") { "%02x".format(it) }
    return "$token@volgatrail.local"
}

private fun icsEscape(value: String): String =
    value.replace("\\", "\\\\")
        .replace("\r\\n", "\\n")
        .replace("\n", "\\n")
        .replace("\r", "\\n")
        .replace(",", "\\,")
        .replace(";", "\\;")

private fun String.shareSafeExportLine(): String =
    replace(Regex("[\\r\\n\\u0000-\\u001F]+"), " ").trim()

private fun StringBuilder.appendIcsLine(value: String) {
    var index = 0
    var lineBytes = 0
    while (index < value.length) {
        val codePoint = value.codePointAt(index)
        val chunk = String(Character.toChars(codePoint))
        val byteCount = chunk.toByteArray(Charsets.UTF_8).size
        if (lineBytes + byteCount > 75) {
            append("\r\n ")
            lineBytes = 1
        }
        append(chunk)
        lineBytes += byteCount
        index += Character.charCount(codePoint)
    }
    append("\r\n")
}
