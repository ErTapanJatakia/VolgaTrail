package com.volgatrail.app.ui.state

import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.PackingItem
import com.volgatrail.app.Trip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineExportFormatterTest {
    @Test
    fun calendarExportsOnlyMatchingTripEventsAndExcludesPrivateNotes() {
        val trip = Trip(4L, "Казань, летом", "Казань", "2027-06-01", "2027-06-03", "PRIVATE TRIP NOTE")
        val events = listOf(
            ItineraryEvent(2L, 4L, "Музей; экскурсия", "2027-06-02", "10:30", "12:00",
                location = "ул. Кремлёвская, 1", notes = "PRIVATE EVENT NOTE", position = 2),
            ItineraryEvent(1L, 4L, "Прогулка", "2027-06-01", notes = "PRIVATE"),
            ItineraryEvent(3L, 99L, "Другой маршрут", "2027-06-01")
        )

        val ics = formatTripCalendarIcs(trip, events, english = false, dtstampUtc = "2027-01-01T00:00:00Z")

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.contains("SUMMARY:Музей\\; экскурсия"))
        assertTrue(ics.contains("LOCATION:ул. Кремлёвская\\, 1"))
        assertTrue(ics.contains("DTSTART:20270602T103000"))
        assertTrue(ics.contains("DTEND:20270602T120000"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20270601"))
        assertFalse(ics.contains("PRIVATE"))
        assertFalse(ics.contains("Другой маршрут"))
        assertTrue(ics.indexOf("SUMMARY:Прогулка") < ics.indexOf("SUMMARY:Музей"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun calendarFoldsLongUtf8LinesWithoutBreakingCodePoints() {
        val trip = Trip(1L, "Поездка", "Россия", "", "", "")
        val longTitle = "Путешествие по Золотому кольцу ".repeat(5)
        val ics = formatTripCalendarIcs(
            trip,
            listOf(ItineraryEvent(1L, 1L, longTitle, "2027-05-01")),
            english = true,
            dtstampUtc = "2027-01-01T00:00:00Z"
        )
        assertTrue(ics.contains("\r\n "))
        ics.split("\r\n").filter { it.isNotEmpty() }.forEach { line ->
            assertTrue("Folded line exceeds 75 UTF-8 octets: ${line.toByteArray(Charsets.UTF_8).size}",
                line.toByteArray(Charsets.UTF_8).size <= 75)
        }
    }

    @Test
    fun packingExportIsBilingualSanitisedAndContainsOnlyChecklistFields() {
        val items = listOf(
            PackingItem(100L, "Паспорт\nи виза", true),
            PackingItem(101L, "Зарядное устройство", false)
        )
        val russian = formatPackingListForSharing(items, english = false, title = "Казань\n2027")
        val english = formatPackingListForSharing(items, english = true, title = "Kazan")

        assertTrue(russian.contains("Список вещей — Казань 2027"))
        assertTrue(russian.contains("[x] Паспорт и виза"))
        assertTrue(russian.contains("[ ] Зарядное устройство"))
        assertTrue(russian.contains("Собрано: 1 из 2"))
        assertTrue(english.contains("Packing list — Kazan"))
        assertTrue(english.contains("Packed: 1 of 2"))
        assertFalse(russian.contains("100"))
        assertFalse(russian.contains("101"))
        assertFalse(russian.contains("\nи виза"))
    }

    @Test
    fun emptyPackingListStillProducesUsefulSummary() {
        assertEquals(
            "VolgaTrail · Packing list\n\n\nPacked: 0 of 0",
            formatPackingListForSharing(emptyList(), english = true)
        )
    }
}
