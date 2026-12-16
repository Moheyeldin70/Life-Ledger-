package com.example.data.local

import com.example.data.model.BudgetRule
import java.util.UUID

/**
 * Provides optional empty-state starter templates ONLY when explicitly requested by the user.
 * No sample or pre-filled data is ever inserted automatically on app launch.
 */
object SeedDataProvider {

    fun createStarterBudgetSplitRules(): List<BudgetRule> = listOf(
        BudgetRule(UUID.randomUUID().toString(), "Personal Expense", "المصروف الشخصي", "個人支出", 30.0, "Personal", 0xFF0284C7, 0),
        BudgetRule(UUID.randomUUID().toString(), "Savings", "الادخار", "貯蓄", 30.0, "Savings", 0xFF059669, 1),
        BudgetRule(UUID.randomUUID().toString(), "Commitments & Debts", "الالتزامات والديون", "固定費・返済", 30.0, "Commitments", 0xFFD97706, 2),
        BudgetRule(UUID.randomUUID().toString(), "Sadaqah / Charity", "الصدقة", "寄付・慈善", 10.0, "Charity", 0xFF7C3AED, 3)
    )
}
