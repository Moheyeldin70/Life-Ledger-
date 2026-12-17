package com.example

import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.RevisionBlock
import com.example.data.model.TutoringSession
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.UserSettings
import com.example.i18n.JapaneseStrings
import com.example.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun fitnessRecord_computesBmiAccuratelyAndHandlesZeroHeight() {
        val record = FitnessRecord(
            date = "2026-12-16",
            heightCm = 176.0,
            weightKg = 74.9
        )
        assertEquals(24.18, record.bmi, 0.05)

        val emptyRecord = FitnessRecord(date = "2026-12-17", weightKg = 0.0)
        assertEquals(0.0, emptyRecord.heightCm, 0.001)
        assertEquals(0.0, emptyRecord.weightKg, 0.001)
        assertEquals(0.0, emptyRecord.bmi, 0.001)
    }

    @Test
    fun models_supportFlexibleUserEditableFields() {
        val j = JapanExpense(dayLabel = "", storeName = "", productName = "")
        assertEquals("", j.dayLabel)
        assertEquals("", j.storeName)
        assertEquals("", j.productName)

        val r = RevisionBlock(date = "", dayLabel = "", subject = "", topic = "")
        assertEquals("", r.subject)
        assertEquals("", r.dayLabel)

        val m = MediaItem(title = "My Book")
        assertEquals(0, m.totalEpisodes)
        assertEquals(0, m.rating)
        assertEquals("", m.startDate)
        assertEquals("", m.finishDate)

        val t = TutoringSession(dayOfWeek = 0, startTime = "", endTime = "", studentName = "")
        assertEquals("", t.studentName)
        assertEquals(0.0, t.feeAmount, 0.001)
    }

    @Test
    fun budgetSplitting_allowsArbitraryPercentagesAndCurrencies() {
        val rules = listOf(
            BudgetRule(id = "1", name = "Living", percentage = 22.5, categoryKey = "Living", currency = "USD"),
            BudgetRule(id = "2", name = "Savings", percentage = 18.0, categoryKey = "Savings", currency = "USD")
        )
        val totalPct = rules.sumOf { it.percentage }
        assertEquals(40.5, totalPct, 0.001)

        val income = 2000.0
        val livingAlloc = income * (rules[0].percentage / 100.0)
        assertEquals(450.0, livingAlloc, 0.001)

        val entry = CashflowEntry(date = "2026-12-17", type = "INCOME", partyOrItem = "Salary", amount = income, currency = "USD")
        assertEquals("USD", entry.currency)
    }

    @Test
    fun habitLog_supportsTypesTimeAndSource() {
        val log = HabitLog(
            date = "2026-12-16",
            timeStr = "14:30",
            status = "RELAPSE",
            habitType = "Hentai",
            sourceOrWebsite = "example.com",
            reflectionNote = "Reflection note"
        )
        assertEquals("Hentai", log.habitType)
        assertEquals("14:30", log.timeStr)
        assertEquals("example.com", log.sourceOrWebsite)
    }

    @Test
    fun userSettings_defaultsCustomHabitTypesAndOfflineMode() {
        val settings = UserSettings()
        assertFalse(settings.skippedAuthOffline)
        assertEquals(listOf("Hentai", "Regular Porn", "Masturbation"), settings.customHabitTypes())
        assertTrue(settings.hiddenBuiltinTrackers().isEmpty())
    }

    @Test
    fun localization_providesValidArabicAndJapaneseWithoutRomaji() {
        val ar = stringsFor(AppLanguage.AR)
        val ja = stringsFor(AppLanguage.JA)
        val en = stringsFor(AppLanguage.EN)

        assertTrue(ar.trackerJapanTitle.contains("اليابان"))
        assertTrue(ar.reportsArchiveTitle.contains("التقريرات"))
        assertTrue(ar.habitTypeLabel.contains("النوع"))
        assertTrue(ja.trackerJapanTitle.contains("日本"))
        assertTrue(en.reportModeBrief.isNotBlank())

        val jaSamples = listOf(
            JapaneseStrings.appTitle,
            JapaneseStrings.navHome,
            JapaneseStrings.navTrackers,
            JapaneseStrings.navReports,
            JapaneseStrings.skipSignInButton,
            JapaneseStrings.habitTypeLabel,
            JapaneseStrings.addCustomTrackerButton
        )
        jaSamples.forEach { text ->
            assertFalse("Unexpected Latin letters in Japanese string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
        }
    }
}
