package com.example.data.local

import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SeedDataProvider {

    private fun dateOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    suspend fun seedIfEmpty(dao: LifeLedgerDao) {
        if (dao.getAllBudgetRulesOnce().isNotEmpty()) return

        val today = dateOffset(0)
        val tomorrow = dateOffset(1)
        val yesterday = dateOffset(-1)

        // 1. Budget Rules (30% / 30% / 30% / 10%)
        dao.upsertBudgetRules(
            listOf(
                BudgetRule("rule_personal", "Personal Expense", "المصروف الشخصي", "個人支出", 30.0, "Personal", 0xFF0284C7, 0),
                BudgetRule("rule_savings", "Savings", "الادخار", "貯蓄", 30.0, "Savings", 0xFF059669, 1),
                BudgetRule("rule_commitments", "Commitments & Debts", "الالتزامات والديون", "固定費・返済", 30.0, "Commitments", 0xFFD97706, 2),
                BudgetRule("rule_sadaqah", "Sadaqah / Charity", "الصدقة", "寄付・慈善", 10.0, "Charity", 0xFF7C3AED, 3)
            )
        )

        // 2. Japan Trip Expenses (Modeled after attached document structure)
        dao.upsertJapanExpenses(
            listOf(
                JapanExpense("jp_1", "Day 1", "Uniqlo Ginza", "Heattech T-shirt", 2, 1990.0, 0.33, "JAPAN", "Apparel", "Warm base layer"),
                JapanExpense("jp_2", "Day 1", "Uniqlo Ginza", "Heattech Trousers", 1, 2990.0, 0.33, "JAPAN", "Apparel", "Extra warm"),
                JapanExpense("jp_3", "Day 1", "Uniqlo Ginza", "Heattech Socks", 3, 590.0, 0.33, "JAPAN", "Apparel", "Thermal socks"),
                JapanExpense("jp_4", "Day 2", "Uniqlo Shibuya", "Pufftech Jacket", 1, 6990.0, 0.33, "JAPAN", "Outerwear", "Lightweight insulated"),
                JapanExpense("jp_5", "Day 2", "Uniqlo Shibuya", "Heattech Ultra Stretch Jeans", 1, 4990.0, 0.33, "JAPAN", "Apparel", "Winter denim"),
                JapanExpense("jp_6", "Day 3", "Loft Tokyo", "Compact Windproof Umbrella", 1, 2400.0, 0.33, "JAPAN", "Gear", "Travel essential"),
                JapanExpense("jp_7", "Day 3", "Matsumoto Kiyoshi", "Face Mask Pack (30pc)", 2, 850.0, 0.33, "JAPAN", "Health", "Transit comfort"),
                JapanExpense("jp_8", "Day 4", "Asakusa Crafts", "Traditional Folding Fan", 1, 1800.0, 0.33, "JAPAN", "Souvenir", "Handcrafted gift"),
                JapanExpense("jp_9", "Pre-Trip", "Cairo Duty Free", "Travel Adapter & Sim", 1, 3500.0, 0.33, "EGYPT", "Travel Prep", "Purchased before flight")
            )
        )

        // 3. Cashflow Ledger (Monthly & Yearly Income / Expense)
        dao.upsertCashflowEntries(
            listOf(
                CashflowEntry("cf_1", dateOffset(-12), "INCOME", "Tutoring Batch — Grade 12", "Teaching", 9500.0, "Monthly tuition"),
                CashflowEntry("cf_2", dateOffset(-8), "INCOME", "Software Freelance Milestone", "Work", 12000.0, "Phase 1 delivery"),
                CashflowEntry("cf_3", dateOffset(-6), "EXPENSE", "Monthly Commitments & Bills", "Commitments", 4200.0, "Utilities & internet"),
                CashflowEntry("cf_4", dateOffset(-4), "EXPENSE", "Groceries & Coffee", "Personal", 1850.0, "Weekly supplies"),
                CashflowEntry("cf_5", dateOffset(-2), "EXPENSE", "Sadaqah Monthly Contribution", "Charity", 2150.0, "10% allocation"),
                CashflowEntry("cf_6", today, "INCOME", "Private Physics Review", "Teaching", 1500.0, "2-hour intensive")
            )
        )

        // 4. Todos
        dao.upsertTodos(
            listOf(
                TodoItem("td_1", "Finalize Calculus & Mechanics mock sheet", "Study", "High", today, false, null, "[{\"title\":\"Select 15 past problems\",\"done\":true},{\"title\":\"Write answer key\",\"done\":false}]", "For evening session"),
                TodoItem("td_2", "Review monthly 30/30/30/10 ledger balance", "Finance", "Medium", today, false, null, "[]", "Verify charity transfer"),
                TodoItem("td_3", "Prepare Japan JR Pass & luggage checklist", "Travel", "High", tomorrow, false, null, "[{\"title\":\"Check passport validity\",\"done\":true},{\"title\":\"Confirm Suica card\",\"done\":false}]", ""),
                TodoItem("td_4", "Grade Ahmed's Physics quiz", "Teaching", "Medium", today, true, System.currentTimeMillis(), "[]", "Score 47/50")
            )
        )

        // 5. Planner Blocks
        dao.upsertPlannerBlocks(
            listOf(
                PlannerBlock("pl_1", today, 3, "08:30", "10:00", "Calculus Integration Drill", "Study", "Daily", true, "Completed chapters 1-2"),
                PlannerBlock("pl_2", today, 3, "14:00", "15:30", "Physics Tutoring — Omar", "Teaching", "Daily", false, "Electromagnetism"),
                PlannerBlock("pl_3", tomorrow, 4, "10:00", "12:00", "Organic Chemistry Synthesis", "Exam", "Exam", false, "Intensive sprint")
            )
        )

        // 6. Fitness Records
        dao.upsertFitnessRecords(
            listOf(
                FitnessRecord("fit_1", dateOffset(-21), 176.0, 77.4, "Standard", 20.1, 56.5, 39.2, 3.0, 7.5, 1740, "Baseline measurement"),
                FitnessRecord("fit_2", dateOffset(-7), 176.0, 75.8, "Standard Muscular", 18.6, 57.4, 40.4, 3.1, 6.8, 1765, "Consistent cardio"),
                FitnessRecord("fit_3", yesterday, 176.0, 74.9, "Athletic", 17.8, 58.1, 41.2, 3.1, 6.2, 1780, "Morning fasted weigh-in")
            )
        )

        // 7. Tutoring Schedule (Weekly)
        dao.upsertTutoringSessions(
            listOf(
                TutoringSession("tut_1", 0, "16:00", "17:30", "Omar Hassan", "Physics", false, "COMPLETED", 450.0, "Wave optics"),
                TutoringSession("tut_2", 1, "17:00", "18:30", "Youssef Adel", "Mathematics", false, "UPCOMING", 500.0, "Differential equations"),
                TutoringSession("tut_3", 2, "15:00", "17:00", "Free Study Window", "Self-Study", true, "UPCOMING", 0.0, "Protected deep work"),
                TutoringSession("tut_4", 3, "14:00", "15:30", "Omar Hassan", "Physics", false, "UPCOMING", 450.0, "Electromagnetism"),
                TutoringSession("tut_5", 5, "18:00", "19:30", "Karim Tarek", "Calculus", false, "UPCOMING", 500.0, "Final exam drills")
            )
        )

        // 8. Intensive Revision Timetable (جدول زنقة الكلاب)
        dao.upsertRevisionBlocks(
            listOf(
                RevisionBlock("rev_1", yesterday, "Day 1", "Mathematics", "Algebra: Matrices & Determinants", 120, true, "Solved 25 problems"),
                RevisionBlock("rev_2", today, "Day 2", "Calculus", "Definite Integrals & Areas", 90, false, "Focus on trig substitutions"),
                RevisionBlock("rev_3", today, "Day 2", "Physics", "Faraday's Law & Inductance", 90, true, "All derivations done"),
                RevisionBlock("rev_4", tomorrow, "Day 3", "Chemistry", "Hydrocarbons & Esters", 120, false, "Reaction map"),
                RevisionBlock("rev_5", dateOffset(2), "Day 4", "Arabic", "النحو والبلاغة — مراجعة شاملة", 90, false, "Past papers"),
                RevisionBlock("rev_6", dateOffset(3), "Day 5", "Islamic", "تفسير وحديث — الوحدة الأولى", 60, false, "Key memorization"),
                RevisionBlock("rev_7", dateOffset(4), "Day 6", "History", "Modern History Timeline", 90, false, "Key treaties"),
                RevisionBlock("rev_8", dateOffset(5), "Day 7", "English", "Essay Structure & Reading Comprehension", 60, false, "Timed practice")
            )
        )

        // 9. Habit Logs (last 10 days clean streak)
        val habitSeed = (0..9).map { offset ->
            HabitLog(dateOffset(-offset), "CLEAN", if (offset == 0) "Focused & disciplined" else "")
        }
        dao.upsertHabitLogs(habitSeed)

        // 10. Media Tracker
        dao.upsertMediaItems(
            listOf(
                MediaItem("med_1", "Frieren: Beyond Journey's End", "Anime", "COMPLETED", 28, 28, 10, "Masterpiece pacing and soundtrack"),
                MediaItem("med_2", "Steins;Gate", "Anime", "COMPLETED", 24, 24, 10, "Time travel classic"),
                MediaItem("med_3", "Vinland Saga S2", "Anime", "WATCHING", 16, 24, 9, "Character growth arc"),
                MediaItem("med_4", "Atomic Habits", "Book", "COMPLETED", 20, 20, 9, "Systems over goals")
            )
        )
    }
}
