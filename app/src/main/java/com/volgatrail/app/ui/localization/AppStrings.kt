package com.volgatrail.app.ui.localization

import java.text.NumberFormat
import java.util.Locale

/**
 * Centralized bilingual strings matching VolgaTrail's existing Russian-first
 * (`english = false`) / English (`english = true`) in-app preference.
 */
object AppStrings {
    fun tr(english: Boolean, ru: String, en: String): String = if (english) en else ru

    fun formatRub(amount: Double, english: Boolean): String {
        val locale = if (english) Locale("en", "IN") else Locale("ru", "RU")
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return if (english) "₽ ${formatter.format(amount)}" else "${formatter.format(amount)} ₽"
    }

    fun formatRubExact(amount: Double, english: Boolean = false): String {
        val locale = if (english) Locale("en", "IN") else Locale("ru", "RU")
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return if (english) "₽ ${formatter.format(amount)}" else "${formatter.format(amount)} ₽"
    }

    fun tripsCountLabel(count: Int, english: Boolean): String =
        if (english) {
            if (count == 1) "1 trip" else "$count trips"
        } else {
            val mod10 = count % 10
            val mod100 = count % 100
            val word = when {
                mod100 in 11..14 -> "поездок"
                mod10 == 1 -> "поездка"
                mod10 in 2..4 -> "поездки"
                else -> "поездок"
            }
            "$count $word"
        }

    fun stopsCountLabel(count: Int, english: Boolean): String =
        if (english) {
            if (count == 1) "1 stop" else "$count stops"
        } else {
            val mod10 = count % 10
            val mod100 = count % 100
            val word = when {
                mod100 in 11..14 -> "остановок"
                mod10 == 1 -> "остановка"
                mod10 in 2..4 -> "остановки"
                else -> "остановок"
            }
            "$count $word"
        }

    fun expensesCountLabel(count: Int, english: Boolean): String =
        if (english) {
            if (count == 1) "1 expense" else "$count expenses"
        } else {
            val mod10 = count % 10
            val mod100 = count % 100
            val word = when {
                mod100 in 11..14 -> "расходов"
                mod10 == 1 -> "расход"
                mod10 in 2..4 -> "расхода"
                else -> "расходов"
            }
            "$count $word"
        }

    fun guidesCountLabel(count: Int, english: Boolean): String =
        if (english) {
            if (count == 1) "1 guide" else "$count guides"
        } else {
            val mod10 = count % 10
            val mod100 = count % 100
            val word = when {
                mod100 in 11..14 -> "путеводителей"
                mod10 == 1 -> "путеводитель"
                mod10 in 2..4 -> "путеводителя"
                else -> "путеводителей"
            }
            "$count $word"
        }
}
