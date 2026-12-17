package com.example

import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.RevisionBlock
import com.example.data.model.TutoringSession
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.CornerStyle
import com.example.data.prefs.NavbarPosition
import com.example.data.prefs.StartTab
import com.example.data.prefs.UiDensity
import com.example.data.prefs.UserSettings
import com.example.i18n.ChineseStrings
import com.example.i18n.JapaneseStrings
import com.example.i18n.stringsFor
import com.example.ui.components.InputSanitizers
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
    fun userSettings_defaultsCustomHabitTypesAndCustomizationOptions() {
        val settings = UserSettings()
        assertFalse(settings.skippedAuthOffline)
        assertEquals(listOf("Hentai", "Regular Porn", "Masturbation"), settings.customHabitTypes())
        assertTrue(settings.hiddenBuiltinTrackers().isEmpty())
        assertEquals(NavbarPosition.AUTO, settings.navbarPosition)
        assertEquals(AccentPalette.OCEAN_TEAL, settings.accentPalette)
        assertEquals(UiDensity.STANDARD, settings.uiDensity)
        assertEquals(CornerStyle.ROUNDED, settings.cornerStyle)
        assertEquals(StartTab.HOME, settings.startTab)
        assertTrue(settings.confirmBeforeDelete)
        assertTrue(settings.showTopBarLangToggle)
        assertTrue(settings.showTopBarThemeToggle)
        assertTrue(settings.showDashboardQuickActions)
        assertTrue(settings.showDashboardKpis)
        assertTrue(settings.showDashboardCashflowChart)
    }

    @Test
    fun localization_supportsAllEightLanguagesAndPureScripts() {
        assertEquals(8, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue("Missing navHome for $lang", s.navHome.isNotBlank())
            assertTrue("Missing navbarPositionLabel for $lang", s.navbarPositionLabel.isNotBlank())
            assertTrue("Missing customizationSection for $lang", s.customizationSection.isNotBlank())
            assertEquals("Expected 7 dayNamesShort for $lang", 7, s.dayNamesShort.size)
        }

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
            JapaneseStrings.addCustomTrackerButton,
            JapaneseStrings.navbarPositionLabel,
            JapaneseStrings.customizationSection
        )
        jaSamples.forEach { text ->
            assertFalse("Unexpected Latin letters in Japanese string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
        }

        val zhSamples = listOf(
            ChineseStrings.navHome,
            ChineseStrings.navTrackers,
            ChineseStrings.navReports,
            ChineseStrings.skipSignInButton,
            ChineseStrings.habitTypeLabel,
            ChineseStrings.addCustomTrackerButton,
            ChineseStrings.navbarPositionLabel,
            ChineseStrings.customizationSection
        )
        zhSamples.forEach { text ->
            assertFalse("Unexpected Latin letters in Chinese string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
        }
    }

    @Test
    fun inputSanitizers_rejectTextInNumericDateAndTimeFields() {
        assertEquals("1234", InputSanitizers.filterIntInput("ab12c-3d4e", maxLength = 4))
        assertEquals("509", InputSanitizers.filterIntInput("٥٠٩abc", maxLength = 5))

        assertEquals("12.59", InputSanitizers.filterDecimalInput("1a2.5b.9", maxLength = 10))
        assertEquals("0.75", InputSanitizers.filterDecimalInput(".75xyz", maxLength = 10))
        assertEquals("34.8", InputSanitizers.filterDecimalInput("٣٤,٨abc", maxLength = 10))

        assertTrue(InputSanitizers.isValidIsoDate("2026-12-17"))
        assertFalse(InputSanitizers.isValidIsoDate("hello"))
        assertFalse(InputSanitizers.isValidIsoDate("2026-02-30"))
        assertFalse(InputSanitizers.isValidIsoDate("2026-13-01"))
        assertFalse(InputSanitizers.isValidIsoDate("", allowBlank = false))
        assertTrue(InputSanitizers.isValidIsoDate("", allowBlank = true))

        assertTrue(InputSanitizers.isValidTime24("09:30"))
        assertTrue(InputSanitizers.isValidTime24("23:59"))
        assertFalse(InputSanitizers.isValidTime24("abc"))
        assertFalse(InputSanitizers.isValidTime24("24:00"))
        assertFalse(InputSanitizers.isValidTime24("12:60"))
        assertFalse(InputSanitizers.isValidTime24("", allowBlank = false))
        assertTrue(InputSanitizers.isValidTime24("", allowBlank = true))
    }
}
