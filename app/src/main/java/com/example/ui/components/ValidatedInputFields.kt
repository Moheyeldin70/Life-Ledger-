package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object InputSanitizers {

    val COMMON_CURRENCIES = listOf(
        "EGP", "JPY", "USD", "EUR", "GBP", "SAR", "AED", "KWD", "QAR", "TRY", "CNY", "CAD", "AUD", "CHF"
    )

    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val time24Regex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun normalizeAsciiDigit(ch: Char): Char? = when (ch) {
        in '0'..'9' -> ch
        in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
        in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
        else -> null
    }

    fun filterIntInput(raw: String, maxLength: Int = 9): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val digit = normalizeAsciiDigit(ch)
            if (digit != null) {
                sb.append(digit)
                if (sb.length >= maxLength) break
            }
        }
        return sb.toString()
    }

    fun filterDecimalInput(raw: String, maxLength: Int = 14): String {
        val sb = StringBuilder(raw.length)
        var seenDot = false
        for (ch in raw) {
            val digit = normalizeAsciiDigit(ch)
            when {
                digit != null -> sb.append(digit)
                (ch == '.' || ch == ',' || ch == '\u066B') && !seenDot -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    seenDot = true
                }
            }
            if (sb.length >= maxLength) break
        }
        return sb.toString()
    }

    fun isValidIsoDate(value: String, allowBlank: Boolean = false): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return allowBlank
        if (!isoDateRegex.matches(trimmed)) return false
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(trimmed) != null
        }.getOrDefault(false)
    }

    fun isValidTime24(value: String, allowBlank: Boolean = false): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return allowBlank
        return time24Regex.matches(trimmed)
    }

    fun isoDateToUtcMillis(value: String): Long? {
        if (!isValidIsoDate(value, allowBlank = false)) return null
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(value.trim())?.time
        }.getOrNull()
    }

    fun utcMillisToIsoDate(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    fun parseHourMinute(value: String): Pair<Int, Int> {
        val trimmed = value.trim()
        if (isValidTime24(trimmed, allowBlank = false)) {
            val parts = trimmed.split(":")
            return parts[0].toInt() to parts[1].toInt()
        }
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun formatTime24(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

@Composable
fun CurrencySelectorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    extraOptions: List<String> = emptyList(),
    testTag: String? = null
) {
    val strings = LocalAppStrings.current
    var expanded by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                expanded = true
            }
        }
    }

    val options = remember(value, extraOptions) {
        (InputSanitizers.COMMON_CURRENCIES + extraOptions + listOf(value.trim()))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val fieldModifier = if (testTag != null) Modifier.fillMaxWidth().testTag(testTag) else Modifier.fillMaxWidth()

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            interactionSource = interactionSource,
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = label)
                }
            },
            modifier = fieldModifier
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { code ->
                val selected = code.equals(value.trim(), ignoreCase = true)
                DropdownMenuItem(
                    text = { Text(code) },
                    trailingIcon = if (selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else null,
                    onClick = {
                        onValueChange(code)
                        expanded = false
                    },
                    modifier = Modifier.testTag("currency_option_${code.lowercase()}")
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(strings.customCurrencyOption) },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    showCustomDialog = true
                },
                modifier = Modifier.testTag("currency_option_custom")
            )
        }
    }

    if (showCustomDialog) {
        var customCode by remember(value) { mutableStateOf(value.trim()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(strings.enterCustomCurrencyTitle) },
            text = {
                OutlinedTextField(
                    value = customCode,
                    onValueChange = { customCode = it.take(8).uppercase() },
                    label = { Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_currency_dialog_input")
                )
            },
            confirmButton = {
                TextButton(
                    enabled = customCode.trim().isNotBlank(),
                    onClick = {
                        onValueChange(customCode.trim())
                        showCustomDialog = false
                    }
                ) {
                    Text(strings.saveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowBlank: Boolean = false,
    testTag: String? = null
) {
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                showDialog = true
            }
        }
    }

    val isInvalid = !InputSanitizers.isValidIsoDate(value, allowBlank = allowBlank)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        singleLine = true,
        isError = isInvalid,
        label = { Text(label) },
        placeholder = { Text("YYYY-MM-DD") },
        interactionSource = interactionSource,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (allowBlank && value.isNotBlank()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = strings.cancelButton)
                    }
                }
                IconButton(onClick = { showDialog = true }) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = label)
                }
            }
        },
        modifier = baseMod
    )

    if (showDialog) {
        val initialMillis = remember(value) {
            InputSanitizers.isoDateToUtcMillis(value) ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onValueChange(InputSanitizers.utcMillisToIsoDate(millis))
                        }
                        showDialog = false
                    }
                ) {
                    Text(strings.saveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowBlank: Boolean = false,
    testTag: String? = null
) {
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }
    var useKeyboardInput by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                showDialog = true
            }
        }
    }

    val isInvalid = !InputSanitizers.isValidTime24(value, allowBlank = allowBlank)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        singleLine = true,
        isError = isInvalid,
        label = { Text(label) },
        placeholder = { Text("HH:mm") },
        interactionSource = interactionSource,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (allowBlank && value.isNotBlank()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = strings.cancelButton)
                    }
                }
                IconButton(onClick = { showDialog = true }) {
                    Icon(Icons.Filled.Schedule, contentDescription = label)
                }
            }
        },
        modifier = baseMod
    )

    if (showDialog) {
        val (initHour, initMinute) = remember(value) { InputSanitizers.parseHourMinute(value) }
        var selectedHour by remember(value) { mutableIntStateOf(initHour) }
        var selectedMinute by remember(value) { mutableIntStateOf(initMinute) }
        var selectingHour by remember { mutableStateOf(true) }
        val timeInputState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .widthIn(min = 300.dp, max = 360.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = {
                            if (useKeyboardInput) {
                                selectedHour = timeInputState.hour
                                selectedMinute = timeInputState.minute
                            }
                            useKeyboardInput = !useKeyboardInput
                        }) {
                            Icon(
                                imageVector = if (useKeyboardInput) Icons.Filled.Schedule else Icons.Filled.Keyboard,
                                contentDescription = label
                            )
                        }
                    }

                    // Keep numeric clock readout and analog dial LTR for universal geometric clarity
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        if (useKeyboardInput) {
                            TimeInput(state = timeInputState)
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TimeReadoutBox(
                                    text = String.format(Locale.US, "%02d", selectedHour),
                                    selected = selectingHour,
                                    onClick = { selectingHour = true }
                                )
                                Text(
                                    text = ":",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                TimeReadoutBox(
                                    text = String.format(Locale.US, "%02d", selectedMinute),
                                    selected = !selectingHour,
                                    onClick = { selectingHour = false }
                                )
                            }

                            CustomAnalogClockDial(
                                selectedHour = selectedHour,
                                selectedMinute = selectedMinute,
                                selectingHour = selectingHour,
                                onHourSelected = { selectedHour = it },
                                onMinuteSelected = { selectedMinute = it },
                                onHourPickFinished = { selectingHour = false },
                                modifier = Modifier
                                    .size(252.dp)
                                    .aspectRatio(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text(strings.cancelButton)
                        }
                        Spacer(Modifier.width(4.dp))
                        TextButton(
                            onClick = {
                                val h = if (useKeyboardInput) timeInputState.hour else selectedHour
                                val m = if (useKeyboardInput) timeInputState.minute else selectedMinute
                                onValueChange(InputSanitizers.formatTime24(h, m))
                                showDialog = false
                            },
                            modifier = Modifier.testTag("time_picker_save_button")
                        ) {
                            Text(strings.saveButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeReadoutBox(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 86.dp, height = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                fontFeatureSettings = "tnum"
            ),
            color = fg
        )
    }
}

@Composable
private fun CustomAnalogClockDial(
    selectedHour: Int,
    selectedMinute: Int,
    selectingHour: Boolean,
    onHourSelected: (Int) -> Unit,
    onMinuteSelected: (Int) -> Unit,
    onHourPickFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val dialBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val innerLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    fun updateFromOffset(offset: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = hypot(dx, dy)
        val radius = minOf(cx, cy)
        val angleRad = atan2(dy, dx) + (PI / 2.0)
        val deg = ((Math.toDegrees(angleRad) % 360.0) + 360.0) % 360.0

        if (selectingHour) {
            val step = ((deg / 30.0).roundToInt()) % 12
            val isInner = dist < radius * 0.68f
            val hour = if (isInner) {
                if (step == 0) 0 else step + 12
            } else {
                if (step == 0) 12 else step
            }
            onHourSelected(hour.coerceIn(0, 23))
        } else {
            val min = ((deg / 6.0).roundToInt()) % 60
            onMinuteSelected(min.coerceIn(0, 59))
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(selectingHour) {
                detectTapGestures { pos ->
                    updateFromOffset(pos, size.width.toFloat(), size.height.toFloat())
                    if (selectingHour) onHourPickFinished()
                }
            }
            .pointerInput(selectingHour) {
                detectDragGestures(
                    onDragStart = { pos ->
                        updateFromOffset(pos, size.width.toFloat(), size.height.toFloat())
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                    },
                    onDragEnd = {
                        if (selectingHour) onHourPickFinished()
                    }
                )
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(cx, cy)
        val outerR = radius * 0.82f
        val innerR = radius * 0.52f
        val badgeR = radius * 0.14f

        // Circular dial face
        drawCircle(color = dialBg, radius = radius, center = Offset(cx, cy))

        // Hand target
        val handAngleDeg: Double
        val handRadius: Float
        if (selectingHour) {
            val isInner = selectedHour == 0 || selectedHour > 12
            val pos = selectedHour % 12
            handAngleDeg = pos * 30.0 - 90.0
            handRadius = if (isInner) innerR else outerR
        } else {
            handAngleDeg = selectedMinute * 6.0 - 90.0
            handRadius = outerR
        }
        val handRad = Math.toRadians(handAngleDeg)
        val tip = Offset(
            x = cx + (handRadius * cos(handRad)).toFloat(),
            y = cy + (handRadius * sin(handRad)).toFloat()
        )

        drawLine(
            color = primary,
            start = Offset(cx, cy),
            end = tip,
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawCircle(color = primary, radius = 9f, center = Offset(cx, cy))
        drawCircle(color = primary, radius = badgeR, center = tip)

        if (selectingHour) {
            // Outer ring: 12, 1..11
            for (i in 0 until 12) {
                val h = if (i == 0) 12 else i
                val rad = Math.toRadians(i * 30.0 - 90.0)
                val x = cx + (outerR * cos(rad)).toFloat()
                val y = cy + (outerR * sin(rad)).toFloat()
                val isSelected = selectedHour == h
                val measured = textMeasurer.measure(
                    text = h.toString(),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) onPrimary else labelColor
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset(x - measured.size.width / 2f, y - measured.size.height / 2f)
                )
            }
            // Inner ring: 00, 13..23
            for (i in 0 until 12) {
                val h = if (i == 0) 0 else i + 12
                val text = if (h == 0) "00" else h.toString()
                val rad = Math.toRadians(i * 30.0 - 90.0)
                val x = cx + (innerR * cos(rad)).toFloat()
                val y = cy + (innerR * sin(rad)).toFloat()
                val isSelected = selectedHour == h
                val measured = textMeasurer.measure(
                    text = text,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) onPrimary else innerLabelColor
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset(x - measured.size.width / 2f, y - measured.size.height / 2f)
                )
            }
        } else {
            // Minute ring: 00, 05, 10 .. 55
            for (i in 0 until 12) {
                val m = i * 5
                val text = String.format(Locale.US, "%02d", m)
                val rad = Math.toRadians(i * 30.0 - 90.0)
                val x = cx + (outerR * cos(rad)).toFloat()
                val y = cy + (outerR * sin(rad)).toFloat()
                val isSelected = selectedMinute == m
                val measured = textMeasurer.measure(
                    text = text,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) onPrimary else labelColor
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset(x - measured.size.width / 2f, y - measured.size.height / 2f)
                )
            }
        }
    }
}
