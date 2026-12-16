package com.example.ui.screens.trackers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.LifeLedgerViewModel
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale

enum class TrackerRoute {
    HUB, JAPAN, BUDGET, FITNESS, TUTORING, REVISION, HABIT, MEDIA
}

private data class TrackerCardSpec(
    val route: TrackerRoute,
    val title: String,
    val subtitle: String,
    val metric: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun TrackersHubScreen(
    state: LifeLedgerUiState,
    activeTracker: TrackerRoute,
    openAddExpenseInitially: Boolean,
    openAddFitnessInitially: Boolean,
    onConsumedQuickDialog: () -> Unit,
    onSelectTracker: (TrackerRoute) -> Unit,
    viewModel: LifeLedgerViewModel
) {
    val strings = LocalAppStrings.current

    if (activeTracker != TrackerRoute.HUB) {
        BackHandler { onSelectTracker(TrackerRoute.HUB) }
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSelectTracker(TrackerRoute.HUB) },
                        modifier = Modifier.testTag("tracker_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                    Spacer(Modifier.width(4.dp))
                    val title = when (activeTracker) {
                        TrackerRoute.JAPAN -> strings.trackerJapanTitle
                        TrackerRoute.BUDGET -> strings.trackerBudgetTitle
                        TrackerRoute.FITNESS -> strings.trackerFitnessTitle
                        TrackerRoute.TUTORING -> strings.trackerTutoringTitle
                        TrackerRoute.REVISION -> strings.trackerRevisionTitle
                        TrackerRoute.HABIT -> strings.trackerHabitTitle
                        TrackerRoute.MEDIA -> strings.trackerMediaTitle
                        TrackerRoute.HUB -> strings.trackersTitle
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
            }
            when (activeTracker) {
                TrackerRoute.JAPAN -> JapanTripScreen(
                    state = state,
                    onUpsert = viewModel::upsertJapanExpense,
                    onDelete = viewModel::deleteJapanExpense,
                    onUpdateRate = viewModel::setYenToEgpRate
                )
                TrackerRoute.BUDGET -> BudgetLedgerScreen(
                    state = state,
                    openAddExpenseInitially = openAddExpenseInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsertCashflow = viewModel::upsertCashflowEntry,
                    onDeleteCashflow = viewModel::deleteCashflowEntry,
                    onUpsertBudgetRule = viewModel::upsertBudgetRule,
                    onDeleteBudgetRule = viewModel::deleteBudgetRule,
                    onApplyStarterSplit = viewModel::applyStarterBudgetSplit
                )
                TrackerRoute.FITNESS -> FitnessScreen(
                    state = state,
                    openAddMetricInitially = openAddFitnessInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsert = viewModel::upsertFitnessRecord,
                    onDelete = viewModel::deleteFitnessRecord,
                    onUpdateTargetWeight = viewModel::setTargetWeightKg
                )
                TrackerRoute.TUTORING -> TutoringScreen(
                    state = state,
                    onUpsert = viewModel::upsertTutoringSession,
                    onDelete = viewModel::deleteTutoringSession
                )
                TrackerRoute.REVISION -> RevisionScreen(
                    state = state,
                    onUpsert = viewModel::upsertRevisionBlock,
                    onToggle = viewModel::toggleRevisionBlock,
                    onDelete = viewModel::deleteRevisionBlock
                )
                TrackerRoute.HABIT -> HabitTrackerScreen(
                    state = state,
                    onMarkCleanToday = viewModel::markCleanToday,
                    onLogHabitEntry = viewModel::logHabitEntry,
                    onDeleteHabitLog = viewModel::deleteHabitLog,
                    onToggleDiscrete = viewModel::setHabitDiscreteMode
                )
                TrackerRoute.MEDIA -> MediaTrackerScreen(
                    state = state,
                    onUpsert = viewModel::upsertMediaItem,
                    onIncrementEpisode = viewModel::incrementMediaEpisode,
                    onDelete = viewModel::deleteMediaItem
                )
                TrackerRoute.HUB -> Unit
            }
        }
        return
    }

    val totalIncome = state.cashflowEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = state.cashflowEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val cards = listOf(
        TrackerCardSpec(
            TrackerRoute.JAPAN,
            strings.trackerJapanTitle,
            strings.trackerJapanSub,
            "¥${String.format(Locale.US, "%,.0f", state.japanExpenses.sumOf { it.totalYen })}",
            Icons.Filled.FlightTakeoff,
            Color(0xFF2563EB)
        ),
        TrackerCardSpec(
            TrackerRoute.BUDGET,
            strings.trackerBudgetTitle,
            strings.trackerBudgetSub,
            "${String.format(Locale.US, "%,.0f", totalIncome - totalExpense)} EGP",
            Icons.Filled.Savings,
            EmeraldSuccess
        ),
        TrackerCardSpec(
            TrackerRoute.FITNESS,
            strings.trackerFitnessTitle,
            strings.trackerFitnessSub,
            state.fitnessRecords.firstOrNull()?.let { "${it.weightKg} kg" } ?: "—",
            Icons.Filled.DirectionsRun,
            CoralAccent
        ),
        TrackerCardSpec(
            TrackerRoute.TUTORING,
            strings.trackerTutoringTitle,
            strings.trackerTutoringSub,
            "${state.tutoringSessions.size} slots",
            Icons.Filled.School,
            MaterialTheme.colorScheme.primary
        ),
        TrackerCardSpec(
            TrackerRoute.REVISION,
            strings.trackerRevisionTitle,
            strings.trackerRevisionSub,
            "${state.revisionBlocks.count { it.isCompleted }}/${state.revisionBlocks.size}",
            Icons.Filled.MenuBook,
            Color(0xFF7C3AED)
        ),
        TrackerCardSpec(
            TrackerRoute.HABIT,
            strings.trackerHabitTitle,
            strings.trackerHabitSub,
            "${state.currentStreak}d",
            Icons.Filled.LocalFireDepartment,
            WarmAmberSecondary
        ),
        TrackerCardSpec(
            TrackerRoute.MEDIA,
            strings.trackerMediaTitle,
            strings.trackerMediaSub,
            "${state.mediaItems.size} items",
            Icons.Filled.Movie,
            Color(0xFF0D9488)
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.trackersTitle, style = MaterialTheme.typography.headlineMedium)
        }
        items(cards, key = { it.route.name }) { spec ->
            Card(
                onClick = { onSelectTracker(spec.route) },
                modifier = Modifier.fillMaxWidth().testTag("tracker_card_${spec.route.name.lowercase()}"),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = spec.color.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                        Icon(spec.icon, contentDescription = null, tint = spec.color, modifier = Modifier.padding(10.dp).size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(2.dp))
                        Text(spec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(spec.metric, style = MaterialTheme.typography.titleMedium, color = spec.color)
                }
            }
        }
    }
}
