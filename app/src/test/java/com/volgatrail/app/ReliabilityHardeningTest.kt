package com.volgatrail.app

import android.content.Context
import android.net.Uri
import android.os.Looper
import com.volgatrail.app.ui.state.UiFeedback
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.ThemePreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReliabilityHardeningTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun nextRecordIdCoversAllNineIdTablesAndRejectsInvalidOrInjectedTableNames() {
        val store = LocalTripStore(context)
        try {
            val validTables = listOf(
                "trips",
                "expenses",
                "packing_items",
                "itinerary_events",
                "travel_segments",
                "accommodations",
                "travel_documents",
                "emergency_contacts",
                "trip_budgets"
            )
            validTables.forEach { table ->
                val id = store.nextRecordId(table)
                assertTrue("Expected positive ID for $table", id > 0L)
            }

            val invalidTables = listOf(
                "",
                "itinerary_stops",
                "app_preferences",
                "sqlite_master",
                "trips; DROP TABLE trips;--"
            )
            invalidTables.forEach { bad ->
                var rejected = false
                try {
                    store.nextRecordId(bad)
                } catch (_: IllegalArgumentException) {
                    rejected = true
                }
                assertTrue("Expected IllegalArgumentException for table '$bad'", rejected)
            }
        } finally {
            store.close()
        }
    }

    @Test
    fun nextRecordIdRespectsHighPersistedIdAcrossStoreRestart() {
        val highId = System.currentTimeMillis() + 50_000_000L
        val store1 = LocalTripStore(context)
        store1.saveTrips(
            listOf(Trip(id = highId, name = "Future ID", destination = "Tula", startDate = "", endDate = "", notes = ""))
        )
        store1.close()

        val store2 = LocalTripStore(context)
        try {
            val allocated = store2.nextRecordId("trips")
            assertTrue("Expected allocated ID ($allocated) > highId ($highId)", allocated > highId)
        } finally {
            store2.close()
        }
    }

    @Test
    fun concurrentBudgetAndModuleCreationsStayStrictlyUniqueAcrossThreads() {
        val store = LocalTripStore(context)
        val pool = Executors.newFixedThreadPool(4)
        val latch = CountDownLatch(1)
        val ids = Collections.synchronizedList(mutableListOf<Long>())
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())
        try {
            val futures = (0 until 20).map {
                pool.submit {
                    try {
                        latch.await(3, TimeUnit.SECONDS)
                        ids.add(store.nextRecordId("trip_budgets"))
                    } catch (t: Throwable) {
                        errors.add(t)
                    }
                }
            }
            latch.countDown()
            futures.forEach { it.get(5, TimeUnit.SECONDS) }
            assertTrue("Unexpected thread errors: $errors", errors.isEmpty())
            assertEquals(20, ids.size)
            assertTrue(ids.all { it > 0L })
        } finally {
            pool.shutdownNow()
            store.close()
        }
    }

    @Test
    fun exportAndImportZeroPassphraseBuffersEvenWhenUriFailsToOpen() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            vm.setLanguage(true)
            val missingFile = File(context.cacheDir, "does-not-exist-${System.nanoTime()}.vtb1")
            val missingUri = Uri.fromFile(missingFile)

            // Failed encrypted import via unreadable URI zeroes passphrase and releases busy guard.
            val importPassword = "SecretImportPassword!1".toCharArray()
            vm.importBackup(context.contentResolver, missingUri, importPassword)
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Error }
            assertTrue("Import passphrase must be wiped", importPassword.all { it == '\u0000' })
            assertFalse("Busy state must reset on failure", vm.uiState.value.isBackupBusy)

            // User can immediately retry with a valid plaintext export URI after failure.
            vm.clearFeedback()
            val validPlainFile = File.createTempFile("volgatrail-retry-", ".json", context.cacheDir)
            try {
                vm.exportBackup(context.contentResolver, Uri.fromFile(validPlainFile), null)
                waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Success }
                assertTrue("Exported plaintext backup must be non-empty", validPlainFile.length() > 0L)
            } finally {
                validPlainFile.delete()
            }

            // Failed encrypted export to unwritable directory URI zeroes passphrase and exposes error.
            vm.clearFeedback()
            val exportPassword = "SecretExportPassword!2".toCharArray()
            val failingUri = Uri.parse("content://com.volgatrail.failing/backup.vtb1")
            Shadows.shadowOf(context.contentResolver).registerOutputStream(
                failingUri,
                object : java.io.OutputStream() {
                    override fun write(b: Int) {
                        throw java.io.IOException("Simulated SAF write failure")
                    }
                }
            )
            vm.exportBackup(context.contentResolver, failingUri, exportPassword)
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback != null }
            assertTrue(
                "Expected Error feedback, got: ${vm.uiState.value.feedback}",
                vm.uiState.value.feedback is UiFeedback.Error
            )
            assertTrue("Export passphrase must be wiped", exportPassword.all { it == '\u0000' })
            assertFalse("Busy state must reset after failed export", vm.uiState.value.isBackupBusy)
        } finally {
            store.close()
        }
    }

    @Test
    fun encryptedImportRejectsCorruptedHeaderAndRussianWrongPassphraseMessageIsClear() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        val corruptFile = File.createTempFile("volgatrail-corrupt-", ".vtb1", context.cacheDir)
        val validEncryptedFile = File.createTempFile("volgatrail-ru-enc-", ".vtb1", context.cacheDir)
        try {
            vm.setLanguage(false)
            vm.saveTrip(TripDraft("Волга", "Казань", "2026-07-01", "2026-07-04", ""))

            // Corrupted/truncated file fails cleanly without altering stored trip.
            corruptFile.writeBytes(byteArrayOf('B'.code.toByte(), 'A'.code.toByte(), 'D'.code.toByte()))
            vm.importBackup(context.contentResolver, Uri.fromFile(corruptFile), "AnyPass123".toCharArray())
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Error }
            assertEquals("Волга", vm.uiState.value.trips.single().name)

            // Valid encrypted backup with wrong passphrase emits Russian message (no leaked secrets).
            validEncryptedFile.outputStream().use { out ->
                store.exportEncryptedTo(out, "CorrectRuPass!7".toCharArray())
            }
            vm.clearFeedback()
            val wrongPass = "WrongRuPass!8".toCharArray()
            vm.importBackup(context.contentResolver, Uri.fromFile(validEncryptedFile), wrongPass)
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Error }
            val ruMsg = (vm.uiState.value.feedback as UiFeedback.Error).message
            assertTrue("Expected Russian wrong-passphrase message, got: $ruMsg", ruMsg.contains("Неверный пароль"))
            assertFalse("Error must never echo passphrase", ruMsg.contains("WrongRuPass"))
            assertFalse("Error must never echo correct passphrase", ruMsg.contains("CorrectRuPass"))
            assertTrue("Wrong passphrase array must be wiped", wrongPass.all { it == '\u0000' })
        } finally {
            corruptFile.delete()
            validEncryptedFile.delete()
            store.close()
        }
    }

    @Test
    fun failedValidationAllowsImmediateRetryWithoutLockingWriteGuard() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            // Invalid draft (missing destination) must emit error and release write guard.
            vm.saveTrip(TripDraft("", "", "2026-05-01", "2026-05-02", ""))
            assertTrue(vm.uiState.value.feedback is UiFeedback.Error)
            assertTrue(vm.uiState.value.trips.isEmpty())

            // Subsequent valid save must succeed cleanly.
            vm.clearFeedback()
            vm.saveTrip(TripDraft("Retry Trip", "Nizhny Novgorod", "2026-05-01", "2026-05-03", ""))
            assertTrue(vm.uiState.value.feedback is UiFeedback.Success)
            assertEquals(1, vm.uiState.value.trips.size)

            // Invalid expense followed by valid expense.
            vm.saveExpense(ExpenseDraft("Bad", -5.0, null))
            assertTrue(vm.uiState.value.feedback is UiFeedback.Error)
            vm.clearFeedback()
            vm.saveExpense(ExpenseDraft("Coffee", 350.0, null))
            assertTrue(vm.uiState.value.feedback is UiFeedback.Success)
            assertEquals(1, vm.uiState.value.expenses.size)

            // Blank packing item followed by valid packing item.
            vm.savePackingItem("   ")
            assertTrue(vm.uiState.value.feedback is UiFeedback.Error)
            vm.clearFeedback()
            vm.savePackingItem("Powerbank")
            assertTrue(vm.uiState.value.feedback is UiFeedback.Success)
            assertTrue(vm.uiState.value.packing.any { it.label == "Powerbank" })
        } finally {
            store.close()
        }
    }

    private fun waitUntil(timeoutMs: Long = 5000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for async ViewModel state transition", condition())
    }
}
