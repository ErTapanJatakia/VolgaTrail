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

    @Test fun leapDayIsAcceptedInLeapYear() {
        assertEquals(null, TripDraft("Поездка", "Казань", "2028-02-29", "", "").validationError())
    }

    @Test fun leapDayIsRejectedOutsideLeapYear() {
        assertTrue(TripDraft("Поездка", "Казань", "2027-02-29", "", "").validationError() != null)
    }

    @Test fun trailingCharactersInDateAreRejected() {
        assertTrue(TripDraft("Поездка", "Казань", "2027-06-01abc", "", "").validationError() != null)
    }

    @Test fun endDateBeforeStartDateIsRejected() {
        assertTrue(TripDraft("Поездка", "Казань", "2027-06-10", "2027-06-05", "").validationError() != null)
    }

    @Test fun tripDraftRetainsStructuredItineraryStops() {
        val stops = listOf("Казань", "Свияжск", "Иннополис")
        val draft = TripDraft("Выходные", "Татарстан", "2027-06-01", "2027-06-03", "Поездка на выходные", stops)
        assertEquals(stops, draft.itineraryStops)
        assertEquals(null, draft.validationError())
    }

    @Test fun tripDraftSupportsNoStructuredStops() {
        val draft = TripDraft("Выходные", "Татарстан", "", "", "Пока без плана")
        assertTrue(draft.itineraryStops.isEmpty())
        assertEquals(null, draft.validationError())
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

    @Test fun negativeExpenseAmountIsRejected() {
        assertTrue(ExpenseDraft("Обед", -1.0).validationError() != null)
    }

    @Test fun blankExpenseDescriptionIsRejected() {
        assertTrue(ExpenseDraft("   ", 120.0).validationError() != null)
    }

    @Test fun positiveFractionalExpenseAmountIsAccepted() {
        assertEquals(null, ExpenseDraft("Проезд", 125.50).validationError())
    }

    @Test fun firstLaunchGetsDefaultPackingChecklist() {
        val items = initialPackingItems(emptyList(), hasSavedList = false)
        assertEquals(5, items.size)
        assertTrue(items.all { !it.packed })
    }

    @Test fun firstLaunchPackingChecklistUsesPositivePersistentIds() {
        val items = initialPackingItems(emptyList(), hasSavedList = false)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), items.map { it.id })
        assertTrue(items.all { it.id > 0 })
    }

    @Test fun deliberatelyEmptyPackingChecklistStaysEmpty() {
        assertTrue(initialPackingItems(emptyList(), hasSavedList = true).isEmpty())
    }

    @Test fun savedPackingChecklistIsPreservedExactly() {
        val saved = listOf(PackingItem(91L, "Camera", true))
        assertEquals(saved, initialPackingItems(saved, hasSavedList = true))
    }

    @Test fun nonFiniteExpenseAmountIsRejected() {
        assertTrue(ExpenseDraft("Обед", Double.NaN).validationError() != null)
        assertTrue(ExpenseDraft("Обед", Double.POSITIVE_INFINITY).validationError() != null)
    }
    @Test fun tripExpenseFilteringReturnsOnlyMatchingRecords() {
        val expenses = listOf(
            Expense(1L, "Train", 1200.0, 7L),
            Expense(2L, "Coffee", 150.0),
            Expense(3L, "Hotel", 3400.0, 8L)
        )
        assertEquals(listOf(expenses[0]), expensesForTrip(expenses, 7L))
    }

    @Test fun totalExpensesAddsAllRecords() {
        assertEquals(4650.0, totalExpenses(listOf(
            Expense(1L, "Train", 1200.0),
            Expense(2L, "Hotel", 3450.0)
        )), 0.001)
    }

    @Test fun totalExpensesRejectsFloatingPointOverflow() {
        try {
            totalExpenses(listOf(
                Expense(1L, "Large one", Double.MAX_VALUE),
                Expense(2L, "Large two", Double.MAX_VALUE)
            ))
            throw AssertionError("An infinite total must never be returned as a valid expense total")
        } catch (_: IllegalArgumentException) {
            // A finite per-record amount can still overflow when aggregated.
        }
    }

    @Test fun deletingTripUnlinksButPreservesItsExpenses() {
        val expenses = listOf(
            Expense(1L, "Train", 1200.0, 7L),
            Expense(2L, "Coffee", 150.0),
            Expense(3L, "Hotel", 3400.0, 8L)
        )
        val updated = detachExpensesFromTrip(expenses, 7L)
        assertEquals(3, updated.size)
        assertEquals(null, updated[0].tripId)
        assertEquals(8L, updated[2].tripId)
        assertEquals(1200.0, updated[0].amount, 0.001)
    }
    @Test fun emptyExpenseCollectionHasZeroTotal() {
        assertEquals(0.0, totalExpenses(emptyList()), 0.001)
    }

    @Test fun expenseFilteringDoesNotChangeOriginalCollection() {
        val expenses = listOf(
            Expense(1L, "Train", 1200.0, 7L),
            Expense(2L, "Coffee", 150.0)
        )
        val before = expenses.toList()
        expensesForTrip(expenses, 7L)
        assertEquals(before, expenses)
    }

    @Test fun unlinkingOneTripLeavesOtherTripAssociationsIntact() {
        val expenses = listOf(
            Expense(1L, "Train", 1200.0, 7L),
            Expense(2L, "Hotel", 3400.0, 8L),
            Expense(3L, "Coffee", 150.0)
        )
        val updated = detachExpensesFromTrip(expenses, 7L)
        assertEquals(null, updated[0].tripId)
        assertEquals(8L, updated[1].tripId)
        assertEquals(null, updated[2].tripId)
    }
    @Test fun tripBudgetAcceptsRecognisedIso4217Currencies() {
        assertEquals(null, TripBudget(1L, 1L, "RUB", 100.0).validationError())
        assertEquals(null, TripBudget(2L, 1L, "USD", 100.0).validationError())
    }

    @Test fun tripBudgetRejectsUnknownThreeLetterCurrencyCodes() {
        assertTrue(TripBudget(1L, 1L, "ZZZ", 100.0).validationError() != null)
        assertTrue(TripBudget(2L, 1L, "rub", 100.0).validationError() != null)
    }

    @Test fun tripFinancialSummaryCalculatesRemainingBudgetAndUtilization() {
        val expenses = listOf(
            Expense(1L, "Train", 2500.0, 42L),
            Expense(2L, "Hotel", 5000.0, 42L),
            Expense(3L, "Coffee", 200.0, 99L)
        )
        val summary = tripFinancialSummary(42L, expenses, TripBudget(1L, 42L, "RUB", 10000.0))
        assertEquals(7500.0, summary.actualExpenses, 0.001)
        assertEquals(2500.0, summary.remainingAmount ?: 0.0, 0.001)
        assertEquals(0.75, summary.utilizationRatio ?: 0.0, 0.001)
        assertTrue(!summary.isOverBudget)
    }

    @Test fun tripFinancialSummaryFlagsOverspending() {
        val summary = tripFinancialSummary(
            42L,
            listOf(Expense(1L, "Hotel", 12000.0, 42L)),
            TripBudget(1L, 42L, "RUB", 10000.0)
        )
        assertEquals(-2000.0, summary.remainingAmount ?: 0.0, 0.001)
        assertTrue(summary.isOverBudget)
    }

    @Test fun tripFinancialSummaryWithoutBudgetStillReportsActualSpend() {
        val summary = tripFinancialSummary(42L, listOf(Expense(1L, "Train", 500.0, 42L)), null)
        assertEquals(500.0, summary.actualExpenses, 0.001)
        assertEquals(null, summary.remainingAmount)
        assertEquals(null, summary.utilizationRatio)
    }

    @Test fun tripFinancialSummaryDoesNotExposeInfiniteUtilizationRatio() {
        val summary = tripFinancialSummary(
            42L,
            listOf(Expense(1L, "Large expense", 1.0e308, 42L)),
            TripBudget(1L, 42L, "RUB", 1.0e-308)
        )
        assertEquals(null, summary.utilizationRatio)
    }

}
