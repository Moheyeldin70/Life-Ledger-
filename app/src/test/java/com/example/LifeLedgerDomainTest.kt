package com.example

import com.example.data.model.FitnessRecord
import com.example.data.model.JapanExpense
import com.example.data.prefs.AppLanguage
import com.example.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeLedgerDomainTest {

    @Test
    fun japanExpense_computesDualCurrencyTotals() {
        val expense = JapanExpense(
            dayLabel = "Day 1",
            storeName = "Uniqlo",
            productName = "Heattech T-shirt",
            quantity = 2,
            unitPriceYen = 1990.0,
            exchangeRateEgpPerYen = 0.33,
            locationScope = "JAPAN"
        )
        assertEquals(3980.0, expense.totalYen, 0.01)
        assertEquals(1313.4, expense.totalEgp, 0.01)
    }

    @Test
    fun fitnessRecord_computesBmiAccurately() {
        val record = FitnessRecord(
            date = "2026-12-16",
            heightCm = 176.0,
            weightKg = 74.9
        )
        assertEquals(24.18, record.bmi, 0.05)
    }

    @Test
    fun localization_providesValidArabicAndJapaneseStrings() {
        val ar = stringsFor(AppLanguage.AR)
        val ja = stringsFor(AppLanguage.JA)
        val en = stringsFor(AppLanguage.EN)

        assertTrue(ar.trackerJapanTitle.contains("اليابان"))
        assertTrue(ar.reportsArchiveTitle.contains("التقريرات"))
        assertTrue(ja.trackerJapanTitle.contains("日本"))
        assertTrue(en.reportModeBrief.isNotBlank())
    }
}
