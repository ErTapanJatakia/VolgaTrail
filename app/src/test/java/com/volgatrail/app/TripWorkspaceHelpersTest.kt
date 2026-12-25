package com.volgatrail.app

import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.state.PackingFilter
import com.volgatrail.app.ui.state.TOTAL_WORKSPACE_MODULES
import com.volgatrail.app.ui.state.TripRecordCounts
import com.volgatrail.app.ui.state.calculateDaysUntilStart
import com.volgatrail.app.ui.state.calculateStayNights
import com.volgatrail.app.ui.state.calculateTripDayNumber
import com.volgatrail.app.ui.state.calculateTripDurationDays
import com.volgatrail.app.ui.state.computeBudgetSnapshot
import com.volgatrail.app.ui.state.filterPackingItems
import com.volgatrail.app.ui.state.formatReadableDateTime
import com.volgatrail.app.ui.state.groupExpensesByTrip
import com.volgatrail.app.ui.state.isDocumentExpired
import com.volgatrail.app.ui.state.populatedWorkspaceModulesCount
import com.volgatrail.app.ui.state.sortAccommodationsChronologically
import com.volgatrail.app.ui.state.sortAndGroupItineraryByDate
import com.volgatrail.app.ui.state.sortContactsByName
import com.volgatrail.app.ui.state.sortTravelSegmentsChronologically
import com.volgatrail.app.ui.state.sumExpensesExact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TripWorkspaceHelpersTest {

    @Test
    fun sortAndGroupItineraryByDateOrdersDaysAndTimesChronologically() {
        val events = listOf(
            ItineraryEvent(1L, 10L, "Dinner", "2027-06-02", "19:00", "21:00"),
            ItineraryEvent(2L, 10L, "Museum", "2027-06-01", "11:00", "13:00"),
            ItineraryEvent(3L, 10L, "Morning walk", "2027-06-01", "08:30", "10:00"),
            ItineraryEvent(4L, 10L, "No time note", "2027-06-01", "", "")
        )
        val grouped = sortAndGroupItineraryByDate(events)
        assertEquals(listOf("2027-06-01", "2027-06-02"), grouped.map { it.date })
        assertEquals(listOf(3L, 2L, 4L), grouped[0].events.map { it.id })
        assertEquals(listOf(1L), grouped[1].events.map { it.id })
    }

    @Test
    fun sortTravelSegmentsChronologicallyPlacesUnscheduledLast() {
        val segments = listOf(
            TravelSegment(1L, 10L, TravelSegmentType.BUS, "", "Kazan", "Sviyazhsk", "", ""),
            TravelSegment(2L, 10L, TravelSegmentType.FLIGHT, "", "Kazan", "Moscow", "2027-06-05T18:00", "2027-06-05T19:40"),
            TravelSegment(3L, 10L, TravelSegmentType.TRAIN, "", "Moscow", "Kazan", "2027-06-01T08:00", "2027-06-01T19:30")
        )
        val ordered = sortTravelSegmentsChronologically(segments)
        assertEquals(listOf(3L, 2L, 1L), ordered.map { it.id })
    }

    @Test
    fun calculateStayNightsAndSortAccommodations() {
        assertEquals(3, calculateStayNights("2027-06-01", "2027-06-04"))
        assertEquals(1, calculateStayNights("2028-02-28", "2028-02-29"))
        assertEquals(0, calculateStayNights("2027-06-01", "2027-06-01"))
        assertNull(calculateStayNights("2027-06-05", "2027-06-02"))
        assertNull(calculateStayNights("", "2027-06-02"))
        assertNull(calculateStayNights("2027-02-30", "2027-03-02"))

        val stays = listOf(
            Accommodation(1L, 10L, "Unscheduled"),
            Accommodation(2L, 10L, "Second", checkInDate = "2027-06-04"),
            Accommodation(3L, 10L, "First", checkInDate = "2027-06-01")
        )
        assertEquals(listOf(3L, 2L, 1L), sortAccommodationsChronologically(stays).map { it.id })
    }

    @Test
    fun documentExpiryCheckHandlesPastTodayFutureAndBlankDates() {
        assertTrue(isDocumentExpired("2027-05-31", "2027-06-01"))
        assertFalse(isDocumentExpired("2027-06-01", "2027-06-01"))
        assertFalse(isDocumentExpired("2027-06-02", "2027-06-01"))
        assertFalse(isDocumentExpired("", "2027-06-01"))
    }

    @Test
    fun sortContactsByNameIsCaseInsensitive() {
        val contacts = listOf(
            EmergencyContact(1L, 10L, "ivan", phone = "+7 900 111 22 33"),
            EmergencyContact(2L, 10L, "Anna", phone = "+7 900 000 00 00"),
            EmergencyContact(3L, 10L, "Boris", phone = "+7 900 222 33 44")
        )
        assertEquals(listOf("Anna", "Boris", "ivan"), sortContactsByName(contacts).map { it.name })
    }

    @Test
    fun budgetAndExpenseArithmeticUsesExactBigDecimalWithoutFxConversion() {
        val expenses = listOf(
            Expense(1L, "Coffee", 0.1, 10L),
            Expense(2L, "Metro", 0.2, 10L)
        )
        assertEquals(BigDecimal("0.30"), sumExpensesExact(expenses))

        val rubBudget = TripBudget(1L, 10L, "RUB", 1.0)
        val rubSnapshot = computeBudgetSnapshot(rubBudget, expenses)!!
        assertTrue(rubSnapshot.isCurrencyComparable)
        assertEquals(BigDecimal("0.70"), rubSnapshot.remainingRub)
        assertNull(rubSnapshot.overBudgetRub)
        assertEquals(0.3f, rubSnapshot.progressFraction ?: 0f, 0.001f)

        val overBudget = computeBudgetSnapshot(TripBudget(1L, 10L, "RUB", 0.2), expenses)!!
        assertEquals(BigDecimal("0.00"), overBudget.remainingRub)
        assertEquals(BigDecimal("0.10"), overBudget.overBudgetRub)
        assertEquals(1.0f, overBudget.progressFraction ?: 0f, 0.001f)

        val eurBudget = TripBudget(1L, 10L, "EUR", 500.0)
        val eurSnapshot = computeBudgetSnapshot(eurBudget, expenses)!!
        assertFalse(eurSnapshot.isCurrencyComparable)
        assertNull(eurSnapshot.remainingRub)
        assertNull(eurSnapshot.overBudgetRub)
        assertNull(eurSnapshot.progressFraction)
    }

    @Test
    fun packingFilterAndExpenseGroupingBehavePredictably() {
        val packing = listOf(
            PackingItem(1L, "Passport", true),
            PackingItem(2L, "Jacket", false)
        )
        assertEquals(2, filterPackingItems(packing, PackingFilter.ALL).size)
        assertEquals(listOf(2L), filterPackingItems(packing, PackingFilter.REMAINING).map { it.id })
        assertEquals(listOf(1L), filterPackingItems(packing, PackingFilter.PACKED).map { it.id })

        val trips = listOf(
            Trip(1L, "Volga", "Kazan", "", "", ""),
            Trip(2L, "Altai", "Barnaul", "", "", "")
        )
        val expenses = listOf(
            Expense(1L, "Ticket", 5000.0, null),
            Expense(2L, "Hotel", 3000.0, 1L),
            Expense(3L, "Train", 2000.0, 2L)
        )
        val groups = groupExpensesByTrip(expenses, trips)
        assertEquals(listOf(2L, 1L, null), groups.map { it.tripId })
        assertEquals("Altai", groups[0].tripName)
        assertEquals(BigDecimal("5000.00"), groups[2].totalRub)
        assertEquals("2027-06-01 · 08:30", formatReadableDateTime("2027-06-01T08:30"))
    }

    @Test
    fun tripDurationCountdownAndDayNumberHandleEdgeCases() {
        assertEquals(1, calculateTripDurationDays("2027-06-01", "2027-06-01"))
        assertEquals(5, calculateTripDurationDays("2027-06-01", "2027-06-05"))
        assertEquals(2, calculateTripDurationDays("2028-02-28", "2028-02-29"))
        assertNull(calculateTripDurationDays("2027-06-05", "2027-06-01"))
        assertNull(calculateTripDurationDays("", "2027-06-05"))
        assertNull(calculateTripDurationDays("2027-02-30", "2027-03-02"))

        assertEquals(10, calculateDaysUntilStart("2027-06-11", "2027-06-01"))
        assertEquals(0, calculateDaysUntilStart("2027-06-01", "2027-06-01"))
        assertEquals(-2, calculateDaysUntilStart("2027-05-30", "2027-06-01"))
        assertNull(calculateDaysUntilStart("", "2027-06-01"))

        assertEquals(1, calculateTripDayNumber("2027-06-01", "2027-06-05", "2027-06-01"))
        assertEquals(3, calculateTripDayNumber("2027-06-01", "2027-06-05", "2027-06-03"))
        assertEquals(5, calculateTripDayNumber("2027-06-01", "2027-06-05", "2027-06-05"))
        assertNull(calculateTripDayNumber("2027-06-01", "2027-06-05", "2027-05-31"))
        assertNull(calculateTripDayNumber("2027-06-01", "2027-06-05", "2027-06-06"))
        assertEquals(1, calculateTripDayNumber("2027-06-01", "", "2027-06-01"))
        assertNull(calculateTripDayNumber("2027-06-01", "", "2027-06-02"))
    }

    @Test
    fun workspaceReadinessAndBilingualPluralsAreAccurate() {
        assertEquals(0, populatedWorkspaceModulesCount(TripRecordCounts()))
        assertEquals(
            3,
            populatedWorkspaceModulesCount(
                TripRecordCounts(events = 2, accommodations = 1, hasBudget = true)
            )
        )
        assertEquals(
            TOTAL_WORKSPACE_MODULES,
            populatedWorkspaceModulesCount(
                TripRecordCounts(
                    events = 1,
                    segments = 1,
                    accommodations = 1,
                    documents = 1,
                    contacts = 1,
                    hasBudget = true
                )
            )
        )

        assertEquals("1 день", AppStrings.daysCountLabel(1, false))
        assertEquals("3 дня", AppStrings.daysCountLabel(3, false))
        assertEquals("5 дней", AppStrings.daysCountLabel(5, false))
        assertEquals("11 дней", AppStrings.daysCountLabel(11, false))
        assertEquals("21 день", AppStrings.daysCountLabel(21, false))
        assertEquals("1 day", AppStrings.daysCountLabel(1, true))
        assertEquals("4 days", AppStrings.daysCountLabel(4, true))

        assertEquals("Завтра", AppStrings.tripCountdownLabel(1, false))
        assertEquals("Starts tomorrow", AppStrings.tripCountdownLabel(1, true))
        assertEquals("Через 5 дней", AppStrings.tripCountdownLabel(5, false))
        assertEquals("In 5 days", AppStrings.tripCountdownLabel(5, true))
        assertEquals("Сегодня", AppStrings.tripCountdownLabel(0, false))
        assertEquals("Starts today", AppStrings.tripCountdownLabel(0, true))

        assertEquals("1 место", AppStrings.highlightsCountLabel(1, false))
        assertEquals("3 места", AppStrings.highlightsCountLabel(3, false))
        assertEquals("5 мест", AppStrings.highlightsCountLabel(5, false))
        assertEquals("3 highlights", AppStrings.highlightsCountLabel(3, true))
    }
}
