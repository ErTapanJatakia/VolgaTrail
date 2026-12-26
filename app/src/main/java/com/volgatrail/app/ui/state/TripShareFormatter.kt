package com.volgatrail.app.ui.state

import com.volgatrail.app.Trip

/**
 * Creates a privacy-conscious, plain-text itinerary for the Android Sharesheet or clipboard.
 *
 * Intentionally excludes free-form trip notes, booking references, accommodation details,
 * document metadata, emergency contacts, budgets, and expenses.
 */
fun formatTripForSharing(
    trip: Trip,
    detail: TripDetailData?,
    english: Boolean
): String = buildString {
    val safeDetail = detail?.takeIf { it.tripId == trip.id }
    appendLine(if (english) "VolgaTrail · Trip itinerary" else "VolgaTrail · Маршрут поездки")
    appendLine()
    appendLine((if (english) "Trip" else "Поездка") + ": " + trip.name.shareSafeLine())
    appendLine((if (english) "Destination" else "Направление") + ": " + trip.destination.shareSafeLine())

    val dates = listOf(trip.startDate, trip.endDate).filter { it.isNotBlank() }
    if (dates.isNotEmpty()) {
        appendLine((if (english) "Dates" else "Даты") + ": " + dates.joinToString(" — "))
    }

    val stops = trip.itineraryStops.map { it.shareSafeLine() }.filter { it.isNotBlank() }
    if (stops.isNotEmpty()) {
        appendLine()
        appendLine(if (english) "Planned stops" else "Планируемые остановки")
        stops.forEachIndexed { index, stop -> appendLine((index + 1).toString() + ". " + stop) }
    }

    val events = safeDetail?.events.orEmpty()
    if (events.isNotEmpty()) {
        appendLine()
        appendLine(if (english) "Itinerary" else "Расписание")
        sortAndGroupItineraryByDate(events).forEach { day ->
            appendLine(day.date)
            day.events.forEach { event ->
                val time = listOf(event.startTime, event.endTime)
                    .filter { it.isNotBlank() }
                    .joinToString("–")
                val location = event.location.shareSafeLine()
                val details = listOf(time, location).filter { it.isNotBlank() }
                val suffix = if (details.isEmpty()) "" else " — " + details.joinToString(" · ")
                appendLine("• " + event.title.shareSafeLine() + suffix)
            }
        }
    }

    val segments = safeDetail?.segments.orEmpty()
    if (segments.isNotEmpty()) {
        appendLine()
        appendLine(if (english) "Transport" else "Транспорт")
        sortTravelSegmentsChronologically(segments).forEach { segment ->
            val departure = segment.departureAt.shareSafeLine()
            val arrival = segment.arrivalAt.shareSafeLine()
            val timing = listOf(
                departure.takeIf { it.isNotBlank() }?.let {
                    (if (english) "Departure" else "Отправление") + ": " + it
                },
                arrival.takeIf { it.isNotBlank() }?.let {
                    (if (english) "Arrival" else "Прибытие") + ": " + it
                }
            ).filterNotNull()
            appendLine("• " + segment.type.label(english) + ": " +
                segment.origin.shareSafeLine() + " → " + segment.destination.shareSafeLine())
            timing.forEach { appendLine("  " + it) }
        }
    }

    appendLine()
    append(
        if (english) {
            "Privacy note: private notes, booking references, accommodation details, documents, emergency contacts, budgets and expenses are excluded."
        } else {
            "Конфиденциальность: личные заметки, номера бронирований, сведения о проживании, документы, экстренные контакты, бюджет и расходы не включены."
        }
    )
}

private fun String.shareSafeLine(): String =
    replace(Regex("[\\r\\n\\u0000-\\u001F]+"), " ").trim()
