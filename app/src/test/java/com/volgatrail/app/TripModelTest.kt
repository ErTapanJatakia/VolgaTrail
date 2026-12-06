package com.volgatrail.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripModelTest {
    @Test fun blankTripNameIsRejected() {
        assertTrue(TripDraft("", "Казань", "", "", "").validationError() != null)
    }

    @Test fun validTripDraftIsAccepted() {
        assertEquals(null, TripDraft("Летняя поездка", "Казань", "2027-06-01", "2027-06-05", "").validationError())
    }

    @Test fun expenseAmountMustBePositive() {
        assertTrue(ExpenseDraft("Обед", 0.0).validationError() != null)
    }
}
