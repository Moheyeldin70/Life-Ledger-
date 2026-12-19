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
import com.example.data.prefs.HomeLayoutPreset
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
        assertEquals(AccentPalette.NAVY_ORANGE, settings.accentPalette)
        assertEquals(UiDensity.STANDARD, settings.uiDensity)
        assertEquals(CornerStyle.ROUNDED, settings.cornerStyle)
        assertEquals(StartTab.HOME, settings.startTab)
        assertTrue(settings.confirmBeforeDelete)
        assertTrue(settings.showTopBarLangToggle)
        assertTrue(settings.showTopBarThemeToggle)
        assertTrue(settings.showDashboardHero)
        assertTrue(settings.showDashboardAiBrief)
        assertTrue(settings.showDashboardQuickActions)
        assertTrue(settings.showDashboardKpis)
        assertTrue(settings.showDashboardCashflowChart)
        assertTrue(settings.showDashboardTodaysTasks)
        assertTrue(settings.showDashboardTodaysStudy)
        assertEquals(HomeLayoutPreset.BALANCED, settings.homeLayoutPreset)
        assertEquals(0, settings.dashboardKpiColumns)
        assertEquals("", settings.dashboardGreetingTagline)
        assertTrue(StartTab.entries.contains(StartTab.AI))
        assertTrue(settings.showDashboardPinned)
        assertEquals(com.example.data.model.TodoSortMode.CUSTOM, settings.todoSortMode)
        assertEquals(com.example.data.model.TodoGroupMode.NONE, settings.todoGroupMode)
        assertEquals(com.example.data.model.TodoViewStyle.CARDS, settings.todoViewStyle)
        assertTrue(settings.todoShowCompleted)
        assertEquals(com.example.data.model.TodoSortMode.DUE_DATE, settings.plannerSortMode)
        assertEquals(com.example.data.model.PlannerViewStyle.CARDS, settings.plannerViewStyle)
        assertTrue(settings.plannerShowCompleted)
    }

    @Test
    fun localization_supportsAllEightLanguagesAndPureScripts() {
        assertEquals(8, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue("Missing navHome for $lang", s.navHome.isNotBlank())
            assertTrue("Missing navAi for $lang", s.navAi.isNotBlank())
            assertTrue("Missing aiBriefTitle for $lang", s.aiBriefTitle.isNotBlank())
            assertTrue("Missing customizeHomeTitle for $lang", s.customizeHomeTitle.isNotBlank())
            assertTrue("Missing homeLayoutPresetLabel for $lang", s.homeLayoutPresetLabel.isNotBlank())
            assertTrue("Missing customCurrencyOption for $lang", s.customCurrencyOption.isNotBlank())
            assertTrue("Missing navbarPositionLabel for $lang", s.navbarPositionLabel.isNotBlank())
            assertTrue("Missing customizationSection for $lang", s.customizationSection.isNotBlank())
            assertTrue("Missing pinLabel for $lang", s.pinLabel.isNotBlank())
            assertTrue("Missing unpinLabel for $lang", s.unpinLabel.isNotBlank())
            assertTrue("Missing pinnedItemsTitle for $lang", s.pinnedItemsTitle.isNotBlank())
            assertTrue("Missing customizeProductivityTitle for $lang", s.customizeProductivityTitle.isNotBlank())
            assertTrue("Missing customizeTabsSection for $lang", s.customizeTabsSection.isNotBlank())
            assertTrue("Missing savedPromptsTitle for $lang", s.savedPromptsTitle.isNotBlank())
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
            JapaneseStrings.navAi,
            JapaneseStrings.navTrackers,
            JapaneseStrings.navReports,
            JapaneseStrings.skipSignInButton,
            JapaneseStrings.habitTypeLabel,
            JapaneseStrings.addCustomTrackerButton,
            JapaneseStrings.navbarPositionLabel,
            JapaneseStrings.customizationSection,
            JapaneseStrings.aiBriefTitle,
            JapaneseStrings.customizeHomeTitle,
            JapaneseStrings.homeLayoutPresetLabel,
            JapaneseStrings.customCurrencyOption,
            JapaneseStrings.pinLabel,
            JapaneseStrings.unpinLabel,
            JapaneseStrings.pinnedItemsTitle,
            JapaneseStrings.pinnedOnlyFilter,
            JapaneseStrings.noPinnedItemsHint,
            JapaneseStrings.renameLabel,
            JapaneseStrings.moveUpLabel,
            JapaneseStrings.moveDownLabel,
            JapaneseStrings.sortByLabel,
            JapaneseStrings.sortCustomOrder,
            JapaneseStrings.sortPinnedFirst,
            JapaneseStrings.sortPriority,
            JapaneseStrings.sortDueDate,
            JapaneseStrings.sortTitle,
            JapaneseStrings.sortStatus,
            JapaneseStrings.groupByLabel,
            JapaneseStrings.groupNone,
            JapaneseStrings.groupCategory,
            JapaneseStrings.groupPriority,
            JapaneseStrings.groupDate,
            JapaneseStrings.groupStatus,
            JapaneseStrings.viewCompactLabel,
            JapaneseStrings.viewBoardLabel,
            JapaneseStrings.showCompletedLabel,
            JapaneseStrings.clearCompletedButton,
            JapaneseStrings.subtasksLabel,
            JapaneseStrings.addSubtaskHint,
            JapaneseStrings.customizeProductivityTitle,
            JapaneseStrings.manageCategoriesLabel,
            JapaneseStrings.managePlannerTagsLabel,
            JapaneseStrings.plannerViewTypesLabel,
            JapaneseStrings.showDashPinnedLabel,
            JapaneseStrings.customizeTabsSection,
            JapaneseStrings.resetOrderButton,
            JapaneseStrings.savePromptLabel,
            JapaneseStrings.savedPromptsTitle
        )
        jaSamples.forEach { text ->
            assertFalse("Unexpected Latin letters in Japanese string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
        }

        val zhSamples = listOf(
            ChineseStrings.navHome,
            ChineseStrings.navAi,
            ChineseStrings.navTrackers,
            ChineseStrings.navReports,
            ChineseStrings.skipSignInButton,
            ChineseStrings.habitTypeLabel,
            ChineseStrings.addCustomTrackerButton,
            ChineseStrings.navbarPositionLabel,
            ChineseStrings.customizationSection,
            ChineseStrings.aiBriefTitle,
            ChineseStrings.customizeHomeTitle,
            ChineseStrings.homeLayoutPresetLabel,
            ChineseStrings.customCurrencyOption,
            ChineseStrings.pinLabel,
            ChineseStrings.unpinLabel,
            ChineseStrings.pinnedItemsTitle,
            ChineseStrings.pinnedOnlyFilter,
            ChineseStrings.noPinnedItemsHint,
            ChineseStrings.renameLabel,
            ChineseStrings.moveUpLabel,
            ChineseStrings.moveDownLabel,
            ChineseStrings.sortByLabel,
            ChineseStrings.sortCustomOrder,
            ChineseStrings.sortPinnedFirst,
            ChineseStrings.sortPriority,
            ChineseStrings.sortDueDate,
            ChineseStrings.sortTitle,
            ChineseStrings.sortStatus,
            ChineseStrings.groupByLabel,
            ChineseStrings.groupNone,
            ChineseStrings.groupCategory,
            ChineseStrings.groupPriority,
            ChineseStrings.groupDate,
            ChineseStrings.groupStatus,
            ChineseStrings.viewCompactLabel,
            ChineseStrings.viewBoardLabel,
            ChineseStrings.showCompletedLabel,
            ChineseStrings.clearCompletedButton,
            ChineseStrings.subtasksLabel,
            ChineseStrings.addSubtaskHint,
            ChineseStrings.customizeProductivityTitle,
            ChineseStrings.manageCategoriesLabel,
            ChineseStrings.managePlannerTagsLabel,
            ChineseStrings.plannerViewTypesLabel,
            ChineseStrings.showDashPinnedLabel,
            ChineseStrings.customizeTabsSection,
            ChineseStrings.resetOrderButton,
            ChineseStrings.savePromptLabel,
            ChineseStrings.savedPromptsTitle
        )
        zhSamples.forEach { text ->
            assertFalse("Unexpected Latin letters in Chinese string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
        }
    }

    @Test
    fun organizationOrderHelpers_moveAndNormalizeKeysDeterministically() {
        val normalized = com.example.data.model.OrganizationCodec.normalizeOrderedKeys(
            saved = listOf("SETTINGS", "HOME", "UNKNOWN"),
            defaults = listOf("HOME", "AI", "TASKS", "SETTINGS")
        )
        assertEquals(listOf("SETTINGS", "HOME", "AI", "TASKS"), normalized)

        val moved = com.example.data.model.OrganizationCodec.moveKeyInOrder(normalized, "AI", -1)
        assertEquals(listOf("SETTINGS", "AI", "HOME", "TASKS"), moved)

        val seeded = com.example.data.model.OrganizationCodec.moveStringIdWithSeed(
            currentOrder = emptyList(),
            visibleIds = listOf("id1", "id2", "id3"),
            targetId = "id3",
            delta = -1
        )
        assertEquals(listOf("id1", "id3", "id2"), seeded)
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

        assertTrue(InputSanitizers.COMMON_CURRENCIES.containsAll(listOf("EGP", "JPY", "USD")))
    }

    @Test
    fun osStrings_supportsAllEightLanguagesWithPureJaAndZhScripts() {
        AppLanguage.entries.forEach { lang ->
            val os = stringsFor(lang).os
            val fields = listOf(
                os.modeOverview, os.modeToday, os.modeInsights, os.modeActivity,
                os.range7Days, os.range30Days, os.range90Days, os.rangeAllTime, os.rangeCustom,
                os.upcomingDeadlinesTitle, os.personalMilestonesTitle, os.recentActivityTitle, os.universalTimelineTitle,
                os.goalsTitle, os.newGoalButton, os.logProgressButton, os.addMilestoneButton,
                os.viewKanban, os.viewCalendar, os.fieldDropdown, os.fieldMultiSelect,
                os.fieldAttachment, os.fieldRelation, os.fieldFormula,
                os.aiPrivacyTitle, os.aiProposalTitle, os.aiApproveAction, os.aiDismissAction,
                os.dataManagementSection, os.encryptedBackupButton, os.autoBackupsTitle, os.trashTitle,
                os.voiceStartButton, os.voiceStopButton, os.voiceCancelButton, os.voiceRecordingLabel,
                os.voiceTranscribingLabel, os.voicePermissionDenied, os.voiceEmptyTranscript, os.voiceDictateHint,
                os.lifeScoreTitle, os.lifeScoreNoData, os.lifeScoreExplainer, os.lifeScoreActivePillars,
                os.lifeScoreUnlogged, os.lifeScorePillarTasks, os.lifeScorePillarGoals, os.lifeScorePillarHabits,
                os.lifeScorePillarStudy, os.lifeScorePillarFinance, os.lifeScoreDisclaimer,
                os.smartInsightsTitle, os.insightDataBadge, os.insightAiBadge, os.insightEmptyHint,
                os.lifeOverviewTitle, os.globalSearchTitle, os.globalSearchHint, os.globalSearchEmpty,
                os.quickAddTitle, os.quickAddSubtitle, os.quickAddGoal, os.quickAddRevision,
                os.quickAddVoiceAi, os.savingsRateLabel, os.spendingBreakdownTitle, os.habitHeatmapTitle,
                os.consistencyRateLabel, os.fitnessInfoNote, os.viewBreakdownAction, os.dailyProgressTitle
            )
            fields.forEach { text ->
                assertTrue("Blank OS string in $lang", text.isNotBlank())
                if (lang == AppLanguage.JA || lang == AppLanguage.ZH) {
                    assertFalse("Unexpected Latin letter in $lang OS string: $text", text.any { it in 'a'..'z' || it in 'A'..'Z' })
                }
            }
        }
    }

    @Test
    fun lifeIntelligenceEngine_computesAnalyticsMoMProductiveWeekAndTimeline() {
        val todos = listOf(
            com.example.data.model.TodoItem(id = "t1", title = "Task 1", dueDate = "2026-12-08", isCompleted = true),
            com.example.data.model.TodoItem(id = "t2", title = "Task 2", dueDate = "2026-12-09", isCompleted = true),
            com.example.data.model.TodoItem(id = "t3", title = "Task 3", dueDate = "2026-12-17", isCompleted = false)
        )
        val cashflow = listOf(
            CashflowEntry(id = "c1", date = "2026-11-15", type = "EXPENSE", partyOrItem = "Rent", amount = 100.0, category = "Housing"),
            CashflowEntry(id = "c2", date = "2026-12-10", type = "EXPENSE", partyOrItem = "Groceries", amount = 150.0, category = "Food"),
            CashflowEntry(id = "c3", date = "2026-12-11", type = "INCOME", partyOrItem = "Salary", amount = 500.0, category = "Work")
        )
        val fitness = listOf(
            FitnessRecord(id = "f1", date = "2026-12-01", heightCm = 176.0, weightKg = 76.0, bodyFatPercent = 20.0),
            FitnessRecord(id = "f2", date = "2026-12-17", heightCm = 176.0, weightKg = 74.5, bodyFatPercent = 18.8)
        )
        val goals = listOf(
            com.example.data.model.Goal(id = "g1", title = "Read 12 Books", targetValue = 12.0, currentValue = 3.0, deadline = "2026-12-20"),
            com.example.data.model.Goal(id = "g2", title = "Run 50km", targetValue = 50.0, currentValue = 50.0, isCompleted = true)
        )
        val milestones = listOf(
            com.example.data.model.GoalMilestone(id = "gm1", goalId = "g2", title = "First 25km", isCompleted = true, completedAt = 1_765_900_000_000L)
        )
        val revision = listOf(
            RevisionBlock(id = "r1", date = "2026-12-08", dayLabel = "Tue", subject = "Math", topic = "Calculus", durationMinutes = 90, isCompleted = true)
        )

        val snap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = todos,
            plannerBlocks = emptyList(),
            cashflow = cashflow,
            japanExpenses = emptyList(),
            fitnessRecords = fitness,
            tutoringSessions = emptyList(),
            revisionBlocks = revision,
            habitLogs = emptyList(),
            mediaItems = emptyList(),
            goals = goals,
            goalMilestones = milestones,
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(defaultCurrency = "USD"),
            currentStreak = 8,
            bestStreak = 10,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-17"
        )

        assertEquals(500.0, snap.thisMonthIncome, 0.001)
        assertEquals(150.0, snap.thisMonthExpense, 0.001)
        assertEquals(100.0, snap.prevMonthExpense, 0.001)
        assertEquals(50.0, snap.expenseMoMChangePct!!, 0.01)
        assertEquals(3, snap.mostProductiveWeekCount) // 2 tasks + 1 revision in W50
        assertEquals(1.5, snap.revisionHoursCompleted, 0.001)
        assertEquals(-1.5, snap.weightDeltaKg!!, 0.001)
        assertEquals(-1.2, snap.bodyFatDeltaPct!!, 0.001)
        assertEquals(1, snap.fallingBehindGoals.size)
        assertEquals("g1", snap.fallingBehindGoals.first().id)
        assertTrue(snap.personalMilestones.any { it.id == "streak_7" })
        assertTrue(snap.personalMilestones.any { it.id == "gm1" })
        assertTrue(snap.recentActivities.isNotEmpty())
        assertTrue(snap.recentActivities.first().date >= snap.recentActivities.last().date)
    }

    @Test
    fun geminiVoiceToText_validatesPayloadAndBuildsLanguagePrompts() {
        assertTrue(com.example.ai.LifeLedgerAiService.validateAudioPayload(ByteArray(0), "audio/mp4").isFailure)
        assertTrue(com.example.ai.LifeLedgerAiService.validateAudioPayload(byteArrayOf(1, 2, 3), "image/png").isFailure)
        assertTrue(com.example.ai.LifeLedgerAiService.validateAudioPayload(ByteArray(19 * 1024 * 1024), "audio/mp4").isFailure)
        assertTrue(com.example.ai.LifeLedgerAiService.validateAudioPayload(byteArrayOf(1, 2, 3, 4), "audio/mp4").isSuccess)

        val jaPrompt = com.example.ai.LifeLedgerAiService.buildTranscriptionPrompt(AppLanguage.JA)
        assertTrue(jaPrompt.contains("never Romaji"))
        val zhPrompt = com.example.ai.LifeLedgerAiService.buildTranscriptionPrompt(AppLanguage.ZH)
        assertTrue(zhPrompt.contains("never Pinyin"))
        val arPrompt = com.example.ai.LifeLedgerAiService.buildTranscriptionPrompt(AppLanguage.AR)
        assertTrue(arPrompt.contains("Arabic"))
    }

    @Test
    fun lifeScoreBreakdown_emptyDataReturnsNullAndDoesNotPenalize() {
        val snap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = emptyList(),
            plannerBlocks = emptyList(),
            cashflow = emptyList(),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = emptyList(),
            habitLogs = emptyList(),
            mediaItems = emptyList(),
            goals = emptyList(),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(),
            currentStreak = 0,
            bestStreak = 0,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-18"
        )
        assertEquals(null, snap.lifeScoreBreakdown.overallScore)
        assertEquals(0, snap.lifeScoreBreakdown.activePillarCount)
        assertEquals(5, snap.lifeScoreBreakdown.totalPillars)
        assertTrue(snap.lifeScoreBreakdown.pillars.all { !it.hasData && it.score == null })
    }

    @Test
    fun lifeScoreBreakdown_partialDataWeightsOnlyActivePillars() {
        val todos = listOf(
            com.example.data.model.TodoItem(id = "t1", title = "A", dueDate = "2026-12-18", isCompleted = true),
            com.example.data.model.TodoItem(id = "t2", title = "B", dueDate = "2026-12-18", isCompleted = false)
        )
        val snap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = todos,
            plannerBlocks = emptyList(),
            cashflow = emptyList(),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = emptyList(),
            habitLogs = emptyList(),
            mediaItems = emptyList(),
            goals = emptyList(),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(),
            currentStreak = 0,
            bestStreak = 0,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-18"
        )
        assertEquals(1, snap.lifeScoreBreakdown.activePillarCount)
        assertEquals(50, snap.lifeScoreBreakdown.overallScore)
    }

    @Test
    fun lifeScoreBreakdown_fullDataCalculatesExpectedWeightedAverage() {
        val snap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = listOf(
                com.example.data.model.TodoItem(id = "t1", title = "Done", dueDate = "2026-12-18", isCompleted = true)
            ),
            plannerBlocks = emptyList(),
            cashflow = listOf(
                CashflowEntry(id = "c1", date = "2026-12-18", type = "INCOME", partyOrItem = "Pay", amount = 1000.0),
                CashflowEntry(id = "c2", date = "2026-12-18", type = "EXPENSE", partyOrItem = "Food", amount = 500.0)
            ),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = listOf(
                RevisionBlock(id = "r1", date = "2026-12-18", dayLabel = "Fri", subject = "Math", topic = "Algebra", isCompleted = true)
            ),
            habitLogs = listOf(
                HabitLog(date = "2026-12-18", status = "CLEAN")
            ),
            mediaItems = emptyList(),
            goals = listOf(
                com.example.data.model.Goal(id = "g1", title = "Goal", targetValue = 10.0, currentValue = 10.0, isCompleted = true)
            ),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(),
            currentStreak = 1,
            bestStreak = 1,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-18"
        )
        assertEquals(5, snap.lifeScoreBreakdown.activePillarCount)
        val overallScore = snap.lifeScoreBreakdown.overallScore
        assertTrue(overallScore != null && overallScore >= 85)
        assertEquals(50.0, snap.savingsRatePct!!, 0.01)
    }

    @Test
    fun smartInsights_emptyDataProducesZeroInsights_andRealDataProducesAccurateAlerts() {
        val emptySnap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = emptyList(),
            plannerBlocks = emptyList(),
            cashflow = emptyList(),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = emptyList(),
            habitLogs = emptyList(),
            mediaItems = emptyList(),
            goals = emptyList(),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(),
            currentStreak = 0,
            bestStreak = 0,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-18"
        )
        assertTrue(emptySnap.smartInsights.isEmpty())

        val richSnap = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = listOf(
                com.example.data.model.TodoItem(id = "t1", title = "Task 1", dueDate = "2026-12-19", isCompleted = false)
            ),
            plannerBlocks = emptyList(),
            cashflow = listOf(
                CashflowEntry(id = "c1", date = "2026-12-10", type = "INCOME", partyOrItem = "Salary", amount = 1000.0),
                CashflowEntry(id = "c2", date = "2026-12-11", type = "EXPENSE", partyOrItem = "Rent", amount = 950.0)
            ),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = emptyList(),
            habitLogs = listOf(HabitLog(date = "2026-12-18", status = "CLEAN")),
            mediaItems = emptyList(),
            goals = listOf(
                com.example.data.model.Goal(id = "g1", title = "Finish book", targetValue = 10.0, currentValue = 2.0, deadline = "2026-12-20")
            ),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(defaultCurrency = "USD"),
            currentStreak = 14,
            bestStreak = 14,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.THIRTY_DAYS),
            todayIso = "2026-12-18"
        )
        assertTrue(richSnap.smartInsights.isNotEmpty())
        assertTrue(richSnap.smartInsights.all { it.sourceTag == "DATA" })
    }

    @Test
    fun globalSearchEngine_filtersByQueryAndCategoryAcrossModules() {
        val state = com.example.ui.LifeLedgerUiState(
            todos = listOf(com.example.data.model.TodoItem(id = "t1", title = "Buy Kyoto Rail Pass", category = "Travel")),
            goals = listOf(com.example.data.model.Goal(id = "g1", title = "Learn Japanese N3", targetValue = 100.0, currentValue = 40.0)),
            cashflowEntries = listOf(CashflowEntry(id = "c1", date = "2026-12-18", type = "EXPENSE", partyOrItem = "Ramen Dinner", amount = 18.0))
        )
        val kyoto = com.example.ui.components.GlobalSearchEngine.search(state, query = "kyoto")
        assertEquals(1, kyoto.size)
        assertEquals("TASKS", kyoto.first().category)

        val goalsOnly = com.example.ui.components.GlobalSearchEngine.search(state, query = "", categoryFilter = "GOALS")
        assertEquals(1, goalsOnly.size)
        assertEquals("g1", goalsOnly.first().targetId)
    }

    @Test
    fun habitHeatmapMatrix_generates84DaysEndingAtTargetDate() {
        val logs = listOf(
            HabitLog(date = "2026-12-18", status = "CLEAN"),
            HabitLog(date = "2026-12-17", status = "RELAPSE")
        )
        val matrix = com.example.ui.components.buildHabitHeatmapMatrix(logs = logs, endDateIso = "2026-12-18", weeks = 12)
        assertEquals(12, matrix.size)
        assertEquals(84, matrix.flatten().size)
        val lastCell = matrix.last().last()
        assertEquals("2026-12-18", lastCell.isoDate)
        assertEquals("CLEAN", lastCell.status)
    }

    @Test
    fun aiProposalValidator_enforcesDatesRangesMultiStepAndFingerprints() {
        val badDate = com.example.ai.AiActionProposal(
            actionType = "ADD_TODO",
            title = "Invalid Date Task",
            summary = "Test invalid date",
            date = "2026-02-30"
        )
        assertTrue(com.example.ai.AiProposalValidator.validate(badDate) is com.example.ai.ProposalValidationResult.Invalid)

        val badCashflow = com.example.ai.AiActionProposal(
            actionType = "ADD_CASHFLOW",
            title = "Lunch",
            summary = "Test negative amount",
            amount = -15.0,
            entryType = "EXPENSE"
        )
        assertTrue(com.example.ai.AiProposalValidator.validate(badCashflow) is com.example.ai.ProposalValidationResult.Invalid)

        val nanCashflow = badCashflow.copy(amount = Double.NaN)
        assertTrue(com.example.ai.AiProposalValidator.validate(nanCashflow) is com.example.ai.ProposalValidationResult.Invalid)

        val badWeight = com.example.ai.AiActionProposal(actionType = "ADD_FITNESS", title = "Weight", summary = "Out of range", weightKg = 5.0)
        assertTrue(com.example.ai.AiProposalValidator.validate(badWeight) is com.example.ai.ProposalValidationResult.Invalid)

        val badDuration = com.example.ai.AiActionProposal(actionType = "ADD_REVISION", title = "Math Rev", summary = "Too long", subject = "Math", durationMinutes = 900)
        assertTrue(com.example.ai.AiProposalValidator.validate(badDuration) is com.example.ai.ProposalValidationResult.Invalid)

        val validTodo = com.example.ai.AiActionProposal(
            actionType = "ADD_TODO",
            title = "Pack bag",
            summary = "Pack travel bag",
            date = "2026-12-20"
        )
        assertTrue(com.example.ai.AiProposalValidator.validate(validTodo) is com.example.ai.ProposalValidationResult.Valid)

        val fp1 = com.example.ai.AiProposalValidator.fingerprint(validTodo)
        val fp2 = com.example.ai.AiProposalValidator.fingerprint(validTodo.copy(title = "  pack bag "))
        assertEquals(fp1, fp2)
    }

    @Test
    fun formulaEngineDetailed_reportsArithmeticSyntaxAndCycleErrors() {
        val cols = listOf(
            com.example.data.local.CustomColumnSpec("a", "A", "NUMBER"),
            com.example.data.local.CustomColumnSpec("loopA", "LoopA", "FORMULA", formula = "loopB + 1"),
            com.example.data.local.CustomColumnSpec("loopB", "LoopB", "FORMULA", formula = "loopA + 1")
        )
        val cells = mapOf("a" to "10")

        val ok = com.example.data.local.FormulaEngine.evaluateRowFormulaDetailed("a * 2 + 5", cells, cols)
        assertTrue(ok is com.example.data.local.FormulaResult.Success)
        assertEquals(25.0, (ok as com.example.data.local.FormulaResult.Success).value, 0.001)

        val divZero = com.example.data.local.FormulaEngine.evaluateRowFormulaDetailed("a / 0", cells, cols)
        assertTrue(divZero is com.example.data.local.FormulaResult.Error)

        val cycle = com.example.data.local.FormulaEngine.evaluateRowFormulaDetailed("loopB + 1", cells, cols, visitedCols = setOf("loopA"))
        assertTrue(cycle is com.example.data.local.FormulaResult.Error)

        val unclosed = com.example.data.local.FormulaEngine.evaluateRowFormulaDetailed("(a + 2", cells, cols)
        assertTrue(unclosed is com.example.data.local.FormulaResult.Error)

        val unknownFn = com.example.data.local.FormulaEngine.evaluateRowFormulaDetailed("EVIL(a)", cells, cols)
        assertTrue(unknownFn is com.example.data.local.FormulaResult.Error)
    }

    @Test
    fun lifeIntelligenceV2_supportsCustomWeightsWindowComparisonAnomaliesAndForecasts() {
        val score = com.example.domain.LifeIntelligenceEngine.computeLifeScore(
            totalTasks = 2,
            completedTasks = 2, // 100
            goalsCount = 1,
            avgGoalPct = 50.0, // 50
            habitLogs = emptyList(),
            totalRevisions = 0,
            completedRevisions = 0,
            totalIncome = 0.0,
            totalExpense = 0.0,
            enabledPillars = setOf("TASKS", "GOALS"),
            customWeights = mapOf("TASKS" to 75, "GOALS" to 25)
        )
        assertEquals(2, score.activePillarCount)
        assertEquals(87, score.overallScore) // (100*75 + 50*25)/100 = 87.5 -> 87 (.toInt())

        val anomalies = com.example.domain.LifeIntelligenceEngine.detectSpendingAnomalies(
            currentByCategory = mapOf("Food" to 320.0, "Rent" to 500.0, "NewCat" to 200.0),
            previousByCategory = mapOf("Food" to 150.0, "Rent" to 500.0)
        )
        assertEquals(1, anomalies.size)
        assertEquals("Food", anomalies.first().category)
        assertTrue(anomalies.first().ratioToPrevious >= 2.1)

        val goal = com.example.data.model.Goal(
            id = "g-pace",
            title = "Run 100km",
            targetValue = 100.0,
            currentValue = 40.0,
            deadline = "2027-01-15"
        )
        val tooFewLogs = listOf(
            com.example.data.model.GoalProgressLog(id = "l1", goalId = "g-pace", date = "2026-12-10", valueDelta = 10.0, totalAfter = 10.0)
        )
        assertTrue(com.example.domain.LifeIntelligenceEngine.computeGoalPaceForecasts(listOf(goal), tooFewLogs, "2026-12-18").isEmpty())

        val validLogs = listOf(
            com.example.data.model.GoalProgressLog(id = "l1", goalId = "g-pace", date = "2026-12-08", valueDelta = 10.0, totalAfter = 10.0),
            com.example.data.model.GoalProgressLog(id = "l2", goalId = "g-pace", date = "2026-12-18", valueDelta = 30.0, totalAfter = 40.0)
        )
        val forecasts = com.example.domain.LifeIntelligenceEngine.computeGoalPaceForecasts(listOf(goal), validLogs, "2026-12-18")
        assertEquals(1, forecasts.size)
        assertEquals(4.0, forecasts.first().dailyPace, 0.001)
        assertEquals("2027-01-02", forecasts.first().projectedCompletionIso)
        assertEquals(true, forecasts.first().isOnTrackForDeadline)

        val snap1y = com.example.domain.LifeIntelligenceEngine.buildSnapshot(
            todos = emptyList(),
            plannerBlocks = emptyList(),
            cashflow = listOf(
                CashflowEntry(id = "c-old", date = "2025-12-01", type = "EXPENSE", partyOrItem = "Trip", amount = 100.0),
                CashflowEntry(id = "c-new", date = "2026-12-01", type = "EXPENSE", partyOrItem = "Trip", amount = 200.0)
            ),
            japanExpenses = emptyList(),
            fitnessRecords = emptyList(),
            tutoringSessions = emptyList(),
            revisionBlocks = emptyList(),
            habitLogs = emptyList(),
            mediaItems = emptyList(),
            goals = emptyList(),
            goalMilestones = emptyList(),
            goalProgressLogs = emptyList(),
            customTables = emptyList(),
            customRows = emptyList(),
            settings = UserSettings(),
            currentStreak = 0,
            bestStreak = 0,
            filter = com.example.domain.AnalyticsRangeFilter(com.example.domain.RangePreset.ONE_YEAR),
            todayIso = "2026-12-18"
        )
        assertEquals(200.0, snap1y.totalExpense, 0.001)
        assertTrue(snap1y.windowComparison != null)
    }

    @Test
    fun globalSearchAndUnifiedCalendar_respectHabitDiscreteModeAndWeekMapping() {
        val stateDiscrete = com.example.ui.LifeLedgerUiState(
            settings = UserSettings(habitDiscreteMode = true),
            habitLogs = listOf(HabitLog(date = "2026-12-18", status = "RELAPSE", habitType = "SensitiveType")),
            tutoringSessions = listOf(TutoringSession(id = "ts1", dayOfWeek = 0, startTime = "18:00", endTime = "19:00", studentName = "Omar"))
        )
        val searchDiscrete = com.example.ui.components.GlobalSearchEngine.search(stateDiscrete, query = "SensitiveType", categoryFilter = "HABITS")
        assertTrue(searchDiscrete.isEmpty())

        val stateVisible = stateDiscrete.copy(settings = UserSettings(habitDiscreteMode = false))
        val searchVisible = com.example.ui.components.GlobalSearchEngine.search(stateVisible, query = "SensitiveType", categoryFilter = "HABITS")
        assertEquals(1, searchVisible.size)

        val weekDates = com.example.ui.components.UnifiedCalendarBuilder.weekDatesContaining("2026-12-18") // Fri
        assertEquals(7, weekDates.size)
        assertEquals("2026-12-12", weekDates.first()) // Saturday
        assertEquals("2026-12-18", weekDates.last()) // Friday

        val calDiscrete = com.example.ui.components.UnifiedCalendarBuilder.buildEvents(stateDiscrete, "2026-12-18")
        val habitEvent = calDiscrete.first { it.moduleKey == "HABITS" }
        assertEquals("Daily Check-in", habitEvent.title)
        assertEquals("", habitEvent.subtitle)

        val tutoringEvent = calDiscrete.first { it.moduleKey == "TUTORING" }
        assertEquals("2026-12-12", tutoringEvent.dateIso)
    }

    @Test
    fun formatAiErrorMessage_preservesRawErrorAndAddsAppCheckHint() {
        val appCheckMsg = com.example.ai.LifeLedgerAiService.formatAiErrorMessage(
            IllegalStateException("Firebase App Check token is invalid.")
        )
        assertTrue(appCheckMsg.contains("Firebase App Check token is invalid."))
        assertTrue(appCheckMsg.contains("Firebase setup"))

        val otherMsg = com.example.ai.LifeLedgerAiService.formatAiErrorMessage(
            IllegalStateException("Network unavailable")
        )
        assertEquals("Network unavailable", otherMsg)
    }
}
