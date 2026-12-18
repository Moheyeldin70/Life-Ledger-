package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.data.prefs.UiDensity
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

val LocalUiDensity = staticCompositionLocalOf { UiDensity.STANDARD }
val LocalConfirmBeforeDelete = staticCompositionLocalOf { true }

enum class TrackerViewMode(val key: String) {
    CARDS("CARDS"),
    TABLE("TABLE"),
    GRID("GRID"),
    KANBAN("KANBAN"),
    CALENDAR("CALENDAR"),
    SCHEDULE("SCHEDULE"),
    CHART("CHART");

    companion object {
        fun fromKey(key: String?): TrackerViewMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CARDS
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackerViewSwitcher(
    selectedMode: TrackerViewMode,
    availableModes: List<TrackerViewMode> = TrackerViewMode.entries,
    onSelectMode: (TrackerViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        availableModes.forEach { mode ->
            val (label, icon) = when (mode) {
                TrackerViewMode.CARDS -> strings.viewCards to Icons.Filled.ViewAgenda
                TrackerViewMode.TABLE -> strings.viewTable to Icons.Filled.TableChart
                TrackerViewMode.GRID -> strings.viewGrid to Icons.Filled.GridView
                TrackerViewMode.KANBAN -> strings.os.viewKanban to Icons.Filled.ViewKanban
                TrackerViewMode.CALENDAR -> strings.os.viewCalendar to Icons.Filled.EventNote
                TrackerViewMode.SCHEDULE -> strings.viewSchedule to Icons.Filled.CalendarMonth
                TrackerViewMode.CHART -> strings.viewChart to Icons.Filled.BarChart
            }
            FilterChip(
                selected = selectedMode == mode,
                onClick = { onSelectMode(mode) },
                leadingIcon = {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(label) },
                modifier = Modifier.testTag("view_mode_${mode.key.lowercase()}")
            )
        }
    }
}

@Composable
fun SpreadsheetTableCard(
    headers: List<String>,
    rows: List<List<String>>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onRowClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    SectionCard(modifier = modifier) {
        Column(modifier = Modifier.horizontalScroll(scrollState)) {
            Row(
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                headers.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .width(128.dp)
                            .padding(horizontal = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            rows.forEachIndexed { rowIdx, row ->
                Row(
                    modifier = Modifier
                        .then(
                            if (onRowClick != null) {
                                Modifier.clickable { onRowClick(rowIdx) }
                            } else {
                                Modifier
                            }
                        )
                        .background(
                            if (rowIdx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            else Color.Transparent
                        )
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    headers.indices.forEach { colIdx ->
                        Text(
                            text = row.getOrElse(colIdx) { "" }.ifBlank { "—" },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(128.dp)
                                .padding(horizontal = 6.dp)
                        )
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val pad = when (LocalUiDensity.current) {
        UiDensity.COMPACT -> 12.dp
        UiDensity.STANDARD -> 16.dp
        UiDensity.SPACIOUS -> 22.dp
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(pad),
            content = content
        )
    }
}

@Composable
fun KpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val pad = when (LocalUiDensity.current) {
        UiDensity.COMPACT -> 10.dp
        UiDensity.STANDARD -> 14.dp
        UiDensity.SPACIOUS -> 18.dp
    }
    Card(
        modifier = modifier,
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column {
            // Subtle top accent strip for crisp scannability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(accentColor.copy(alpha = 0.65f))
            )
            Column(modifier = Modifier.padding(pad)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(17.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    message: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    SectionCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    itemName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!LocalConfirmBeforeDelete.current) {
        LaunchedEffect(Unit) {
            onConfirm()
            onDismiss()
        }
        return
    }
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = CrimsonError) },
        title = { Text(strings.deleteButton) },
        text = { Text("${strings.confirmDelete}\n\"$itemName\"") },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = CrimsonError),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(strings.deleteButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
fun CashflowBarChart(
    incomeTotal: Double,
    expenseTotal: Double,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(incomeTotal, expenseTotal, 1.0)
    val incomeColor = EmeraldSuccess
    val expenseColor = CrimsonError
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            val barHeight = (size.height - 24f) / 2f
            val incomeRatio = (incomeTotal / maxVal).toFloat().coerceIn(0f, 1f)
            val expenseRatio = (expenseTotal / maxVal).toFloat().coerceIn(0f, 1f)

            // Income track & bar
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, 4f),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = incomeColor,
                topLeft = Offset(0f, 4f),
                size = Size((size.width * incomeRatio).coerceAtLeast(8f), barHeight),
                cornerRadius = CornerRadius(12f, 12f)
            )

            // Expense track & bar
            val secondTop = barHeight + 18f
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, secondTop),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = expenseColor,
                topLeft = Offset(0f, secondTop),
                size = Size((size.width * expenseRatio).coerceAtLeast(8f), barHeight),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}

@Composable
fun TrendSparkChart(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val minV = values.minOrNull() ?: 0.0
    val maxV = values.maxOrNull() ?: 1.0
    val span = (maxV - minV).takeIf { it > 0.001 } ?: 1.0
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val pad = 12f
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        // Reference lines
        for (i in 0..2) {
            val y = pad + (h / 2f) * i
            drawLine(gridColor, Offset(pad, y), Offset(pad + w, y), strokeWidth = 1.5f)
        }

        val path = Path()
        val points = values.mapIndexed { idx, v ->
            val x = pad + (w * idx / (values.size - 1).coerceAtLeast(1))
            val norm = ((v - minV) / span).toFloat()
            val y = pad + h - (norm * h)
            Offset(x, y)
        }

        points.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 7f, center = pt)
        }
    }
}

@Composable
fun PinToggleIconButton(
    isPinned: Boolean,
    onClick: (() -> Unit)? = null,
    onToggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    tint: Color? = null
) {
    val strings = LocalAppStrings.current
    val action = onClick ?: onToggle ?: {}
    val appliedModifier = if (!testTag.isNullOrBlank()) modifier.testTag(testTag) else modifier
    IconButton(
        onClick = action,
        modifier = appliedModifier
    ) {
        Icon(
            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (isPinned) strings.unpinLabel else strings.pinLabel,
            tint = tint ?: if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun MoveUpDownButtons(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = strings.moveUpLabel,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = strings.moveDownLabel,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun RenameItemDialog(
    title: String,
    initialValue: String,
    fieldLabel: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(fieldLabel.ifBlank { strings.renameLabel }) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_item_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.trim().isNotBlank()) {
                        onConfirm(text.trim())
                    }
                },
                enabled = text.trim().isNotBlank(),
                modifier = Modifier.testTag("rename_item_confirm")
            ) {
                Text(strings.saveButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}

