package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.GeneratedReport
import com.example.i18n.LocalAppStrings
import com.example.pdf.ReportMode
import com.example.pdf.ReportPeriod
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    state: LifeLedgerUiState,
    onGenerateReport: (ReportPeriod, ReportMode, String) -> Unit,
    onDeleteReport: (GeneratedReport) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var selectedPeriod by remember(state.settings.defaultReportPeriod) {
        mutableStateOf(
            ReportPeriod.entries.firstOrNull { it.name == state.settings.defaultReportPeriod } ?: ReportPeriod.WEEK
        )
    }
    var selectedMode by remember(state.settings.defaultReportMode) {
        mutableStateOf(
            ReportMode.entries.firstOrNull { it.name == state.settings.defaultReportMode } ?: ReportMode.BRIEF
        )
    }
    var refDate by remember { mutableStateOf(today) }

    var previewingReport by remember { mutableStateOf<GeneratedReport?>(null) }
    var pendingDelete by remember { mutableStateOf<GeneratedReport?>(null) }
    var reportToSave by remember { mutableStateOf<GeneratedReport?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val src = reportToSave?.filePath?.let { File(it) }
        if (uri != null && src != null && src.exists()) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            }
        }
        reportToSave = null
    }

    fun sharePdf(report: GeneratedReport) {
        val file = File(report.filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${report.title} (${report.reportCode})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, strings.shareButton))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionCard {
                Text(strings.reportsHeader, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${strings.userNameLabel}: ${state.settings.userName.ifBlank { state.settings.googleAccountName.ifBlank { strings.appTitle } }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ReportPeriod.DAY to strings.reportPeriodDay,
                        ReportPeriod.WEEK to strings.reportPeriodWeek,
                        ReportPeriod.MONTH to strings.reportPeriodMonth,
                        ReportPeriod.YEAR to strings.reportPeriodYear
                    ).forEach { (p, label) ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { selectedPeriod = p },
                            label = { Text(label) },
                            modifier = Modifier.testTag("period_chip_${p.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedMode == ReportMode.BRIEF,
                        onClick = { selectedMode = ReportMode.BRIEF },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("mode_brief_button")
                    ) { Text(strings.reportModeBrief) }
                    SegmentedButton(
                        selected = selectedMode == ReportMode.DETAILED,
                        onClick = { selectedMode = ReportMode.DETAILED },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("mode_detailed_button")
                    ) { Text(strings.reportModeDetailed) }
                }

                Spacer(Modifier.height(10.dp))
                DatePickerField(
                    value = refDate,
                    onValueChange = { refDate = it },
                    label = strings.dayLabel,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "report_ref_date_input"
                )

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onGenerateReport(selectedPeriod, selectedMode, refDate) },
                    enabled = !state.isGeneratingPdf && InputSanitizers.isValidIsoDate(refDate),
                    modifier = Modifier.fillMaxWidth().testTag("generate_pdf_button")
                ) {
                    if (state.isGeneratingPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(strings.generatePdfButton)
                }
            }
        }

        item {
            Text(strings.reportsArchiveTitle, style = MaterialTheme.typography.titleLarge)
        }

        if (state.generatedReports.isEmpty()) {
            item { EmptyStateCard(strings.noReportsYet, icon = Icons.Filled.PictureAsPdf) }
        } else {
            items(state.generatedReports, key = { it.id }) { report ->
                val issueFmt = remember(report.generatedAtMillis) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(report.generatedAtMillis))
                }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = report.reportCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(issueFmt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${report.userName} • ${report.coveredDateRange}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (report.summaryPreview.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(report.summaryPreview, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { previewingReport = report },
                            modifier = Modifier.testTag("preview_report_button_${report.id}")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.previewButton)
                        }
                        IconButton(
                            onClick = {
                                reportToSave = report
                                savePdfLauncher.launch("${report.reportCode}.pdf")
                            },
                            modifier = Modifier.testTag("save_report_button_${report.id}")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = strings.shareButton)
                        }
                        IconButton(
                            onClick = { sharePdf(report) },
                            modifier = Modifier.testTag("share_report_button_${report.id}")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = strings.shareButton)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { pendingDelete = report },
                            modifier = Modifier.testTag("delete_report_button_${report.id}")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }

    previewingReport?.let { report ->
        PdfPreviewDialog(
            report = report,
            onDismiss = { previewingReport = null },
            onShare = { sharePdf(report) }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.reportCode,
            onConfirm = { onDeleteReport(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun PdfPreviewDialog(
    report: GeneratedReport,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val strings = LocalAppStrings.current
    val file = remember(report.filePath) { File(report.filePath) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(report.filePath, pageIndex) {
        var fd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        if (file.exists()) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                fd = pfd
                val pdfRenderer = PdfRenderer(pfd)
                renderer = pdfRenderer
                pageCount = pdfRenderer.pageCount
                val idx = pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                if (pageCount > 0) {
                    pdfRenderer.openPage(idx).use { page ->
                        val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        renderedBitmap = bmp
                    }
                }
            }
        }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { fd?.close() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${report.title} (${pageIndex + 1}/${pageCount.coerceAtLeast(1)})") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                renderedBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = report.title,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    )
                } ?: Text("Unable to render PDF preview.")
                if (pageCount > 1) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) { Text("<") }
                        OutlinedButton(enabled = pageIndex < pageCount - 1, onClick = { pageIndex++ }) { Text(">") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onShare) { Text(strings.shareButton) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
        }
    )
}
