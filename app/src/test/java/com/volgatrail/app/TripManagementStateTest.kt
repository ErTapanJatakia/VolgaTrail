package com.volgatrail.app

import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripTimelineStatus
import com.volgatrail.app.ui.state.buildDashboardSummary
import com.volgatrail.app.ui.state.classifyTrip
import com.volgatrail.app.ui.state.tripMatchesQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripManagementStateTest {
    private val today = "2027-06-15"

    @Test
    fun classifyTripHandlesUpcomingOngoingCompletedAndFlexibleDates() {
        val upcoming = Trip(1L, "Kazan", "Kazan", "2027-07-01", "2027-07-05", "")
        val ongoing = Trip(2L, "Sochi", "Sochi", "2027-06-10", "2027-06-20", "")
        val completed = Trip(3L, "Moscow", "Moscow", "2027-05-01", "2027-05-05", "")
        val flexible = Trip(4L, "Baikal", "Irkutsk", "", "", "")

        assertEquals(TripTimelineStatus.UPCOMING, classifyTrip(upcoming, today))
        assertEquals(TripTimelineStatus.ONGOING, classifyTrip(ongoing, today))
        assertEquals(TripTimelineStatus.COMPLETED, classifyTrip(completed, today))
        assertEquals(TripTimelineStatus.UNSCHEDULED, classifyTrip(flexible, today))
    }

    @Test
    fun tripMatchesQueryChecksNameDestinationNotesAndStops() {
        val trip = Trip(1L, "Volga Weekend", "Kazan", "", "", "Bring umbrella", listOf("Sviyazhsk", "Kremlin"))
        assertTrue(tripMatchesQuery(trip, ""))
        assertTrue(tripMatchesQuery(trip, "kazan"))
        assertTrue(tripMatchesQuery(trip, "WEEKEND"))
        assertTrue(tripMatchesQuery(trip, "umbrella"))
        assertTrue(tripMatchesQuery(trip, "sviyazhsk"))
        assertFalse(tripMatchesQuery(trip, "Kamchatka"))
    }

    @Test
    fun dashboardSummaryCountsAndOrdersSpotlightAndRecentTrips() {
        val trips = listOf(
            Trip(1L, "Completed", "Moscow", "2027-01-01", "2027-01-03", ""),
            Trip(2L, "Upcoming", "Kazan", "2027-08-01", "2027-08-04", ""),
            Trip(3L, "Ongoing", "Sochi", "2027-06-14", "2027-06-18", "")
        )
        val expenses = listOf(Expense(10L, "Train", 2500.0, 2L))
        val packing = listOf(PackingItem(20L, "Passport", true), PackingItem(21L, "Map", false))

        val summary = buildDashboardSummary(
            trips = trips,
            expenses = expenses,
            packing = packing,
            recentTripIds = listOf(1L, 999L),
            todayIso = today
        )

        assertEquals(3, summary.totalTrips)
        assertEquals(1, summary.upcomingTrips)
        assertEquals(1, summary.ongoingTrips)
        assertEquals(1, summary.completedTrips)
        assertEquals(3L, summary.spotlightTrip?.id)
        assertEquals(TripTimelineStatus.ONGOING, summary.spotlightStatus)
        assertEquals(1L, summary.recentTrips.first().id)
        assertEquals(3, summary.recentTrips.size)
        assertEquals(1, summary.packedCount)
        assertEquals(2, summary.packingTotal)
        assertEquals(2500.0, summary.totalExpensesRub, 0.001)
    }

    @Test
    fun tripFilterMatchesCorrespondingStatuses() {
        assertTrue(TripFilter.ALL.matches(TripTimelineStatus.ONGOING))
        assertTrue(TripFilter.UPCOMING.matches(TripTimelineStatus.UPCOMING))
        assertFalse(TripFilter.UPCOMING.matches(TripTimelineStatus.COMPLETED))
    }
}
