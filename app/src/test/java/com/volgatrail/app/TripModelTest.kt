package com.volgatrail.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripModelTest {
    @Test fun blankTripNameIsRejected() {
        assertTrue(TripDraft("", "Казань", "", "", "").validationError() != null)
    }

    @Test fun blankDestinationIsRejected() {
        assertTrue(TripDraft("Летняя поездка", " ", "", "", "").validationError() != null)
    }

    @Test fun validTripDraftIsAccepted() {
        assertEquals(null, TripDraft("Летняя поездка", "Казань", "2027-06-01", "2027-06-05", "").validationError())
    }

    @Test fun malformedTripDateIsRejected() {
        assertTrue(TripDraft("Поездка", "Казань", "01-06-2027", "", "").validationError() != null)
    }

    @Test fun impossibleCalendarDateIsRejected() {
        assertTrue(TripDraft("Поездка", "Казань", "2027-02-30", "", "").validationError() != null)
    }

    @Test fun endDateBeforeStartDateIsRejected() {
        assertTrue(TripDraft("Поездка", "Казань", "2027-06-10", "2027-06-05", "").validationError() != null)
    }

    @Test fun expenseCanBeAssociatedWithATrip() {
        val draft = ExpenseDraft("Train", 1250.0, 42L)
        assertEquals(42L, draft.tripId)
        assertEquals(null, draft.validationError())
    }

    @Test fun expenseCanRemainUnassignedToATrip() {
        val draft = ExpenseDraft("Coffee", 180.0)
        assertEquals(null, draft.tripId)
        assertEquals(null, draft.validationError())
    }

    @Test fun expenseAmountMustBePositive() {
        assertTrue(ExpenseDraft("Обед", 0.0).validationError() != null)
    }

    @Test fun nonFiniteExpenseAmountIsRejected() {
        assertTrue(ExpenseDraft("Обед", Double.NaN).validationError() != null)
        assertTrue(ExpenseDraft("Обед", Double.POSITIVE_INFINITY).validationError() != null)
    }
}
