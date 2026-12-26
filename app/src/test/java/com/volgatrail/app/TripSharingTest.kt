package com.volgatrail.app

import com.volgatrail.app.ui.state.TripDetailData
import com.volgatrail.app.ui.state.formatTripForSharing
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSharingTest {

    @Test
    fun russianShareIncludesTripStopsEventsAndTransportInChronologicalOrder() {
        val trip = Trip(
            id = 7L,
            name = "Казань",
            destination = "Казань и Свияжск",
            startDate = "2027-06-01",
            endDate = "2027-06-04",
            notes = "Private trip note",
            itineraryStops = listOf("Кремль", "Свияжск")
        )
        val detail = TripDetailData(
            tripId = 7L,
            events = listOf(
                ItineraryEvent(2L, 7L, "Музей", "2027-06-02", "11:00", "12:00", "Кремль"),
                ItineraryEvent(1L, 7L, "Завтрак", "2027-06-01", "08:30", "09:00", "Центр")
            ),
            segments = listOf(
                TravelSegment(2L, 7L, TravelSegmentType.BUS, origin = "Казань", destination = "Свияжск", departureAt = "2027-06-03T09:00"),
                TravelSegment(1L, 7L, TravelSegmentType.TRAIN, origin = "Москва", destination = "Казань", departureAt = "2027-06-01T06:00")
            )
        )

        val text = formatTripForSharing(trip, detail, english = false)

        assertTrue(text.contains("Поездка: Казань"))
        assertTrue(text.contains("Направление: Казань и Свияжск"))
        assertTrue(text.contains("1. Кремль"))
        assertTrue(text.contains("2. Свияжск"))
        val scheduleStart = text.indexOf("Расписание")
        assertTrue(text.indexOf("2027-06-01", scheduleStart) < text.indexOf("2027-06-02", scheduleStart))
        assertTrue(text.indexOf("Москва → Казань") < text.indexOf("Казань → Свияжск"))
        assertTrue(text.contains("Музей"))
        assertTrue(text.contains("Конфиденциальность"))
    }

    @Test
    fun englishShareUsesEnglishLabelsAndExcludesPrivateAndUnrelatedRecords() {
        val trip = Trip(
            id = 8L,
            name = "Private itinerary",
            destination = "Saint Petersburg",
            startDate = "2027-07-01",
            endDate = "2027-07-03",
            notes = "DO NOT SHARE THIS NOTE"
        )
        val detail = TripDetailData(
            tripId = 8L,
            events = listOf(
                ItineraryEvent(
                    1L, 8L, "Hermitage visit", "2027-07-02", "10:00",
                    location = "Palace Square", notes = "DO NOT SHARE EVENT NOTES"
                )
            ),
            segments = listOf(
                TravelSegment(
                    1L, 8L, TravelSegmentType.TRAIN, provider = "Private Rail",
                    origin = "Moscow", destination = "Saint Petersburg",
                    departureAt = "2027-07-01T07:00", bookingRef = "BOOKING-SECRET",
                    notes = "DO NOT SHARE SEGMENT NOTES"
                )
            ),
            accommodations = listOf(
                Accommodation(1L, 8L, "Private Hotel", address = "Private address", confirmationCode = "HOTEL-SECRET")
            ),
            documents = listOf(
                TravelDocument(1L, 8L, "Passport", issuer = "Issuer", notes = "DOCUMENT-SECRET")
            ),
            contacts = listOf(
                EmergencyContact(1L, 8L, "Emergency Person", phone = "+7 900 000 00 00")
            ),
            budget = TripBudget(1L, 8L, "RUB", 50000.0)
        )
        val text = formatTripForSharing(trip, detail, english = true)

        assertTrue(text.contains("Trip: Private itinerary"))
        assertTrue(text.contains("Destination: Saint Petersburg"))
        assertTrue(text.contains("Itinerary"))
        assertTrue(text.contains("Transport"))
        assertFalse(text.contains("DO NOT SHARE"))
        assertFalse(text.contains("BOOKING-SECRET"))
        assertFalse(text.contains("HOTEL-SECRET"))
        assertFalse(text.contains("Private Hotel"))
        assertFalse(text.contains("Private address"))
        assertFalse(text.contains("DOCUMENT-SECRET"))
        assertFalse(text.contains("Emergency Person"))
        assertFalse(text.contains("+7 900"))
        assertFalse(text.contains("50000"))
        assertFalse(text.contains("Private Rail"))
    }

    @Test
    fun mismatchedTripDetailIsNotIncludedAndLineBreaksAreSanitized() {
        val trip = Trip(
            id = 10L,
            name = "Line one\nLine two",
            destination = "Kazan",
            startDate = "",
            endDate = "",
            notes = ""
        )
        val unrelated = TripDetailData(
            tripId = 99L,
            events = listOf(ItineraryEvent(1L, 99L, "Other trip event", "2027-08-01"))
        )

        val text = formatTripForSharing(trip, unrelated, english = true)

        assertTrue(text.contains("Trip: Line one Line two"))
        assertFalse(text.contains("Other trip event"))
        assertTrue(text.contains("Privacy note"))
    }
}
