package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = true
        )
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .widthIn(min = 310.dp, max = 380.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleLarge)
                        IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                            Icon(
                                imageVector = if (useKeyboardInput) Icons.Filled.Schedule else Icons.Filled.Keyboard,
                                contentDescription = label
                            )
                        }
                    }

                    if (useKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(
                            state = timePickerState,
                            layoutType = TimePickerLayoutType.Vertical
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text(strings.cancelButton)
                        }
                        TextButton(
                            onClick = {
                                onValueChange(InputSanitizers.formatTime24(timePickerState.hour, timePickerState.minute))
                                showDialog = false
                            }
                        ) {
                            Text(strings.saveButton)
                        }
                    }
                }
            }
        }
    }
}
