package com.example.bptracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.EntryInputStyle
import com.example.bptracker.domain.model.MealContext
import com.example.bptracker.domain.model.MeasurementArm
import com.example.bptracker.domain.model.MeasurementPosture
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.BpClassifier
import com.example.bptracker.ui.components.BpCategoryBadge
import com.example.bptracker.ui.components.WheelMetricColumn
import com.example.bptracker.ui.theme.DiastolicLineColor
import com.example.bptracker.ui.theme.PulseLineColor
import com.example.bptracker.ui.theme.SystolicLineColor
import com.example.bptracker.ui.theme.accentColor
import com.example.bptracker.ui.theme.containerColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val entryDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val entryTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditReadingDialog(
    initialRecord: BloodPressureRecord?,
    lastKnownRecord: BloodPressureRecord?,
    guideline: BpGuideline,
    weightUnit: WeightUnit,
    inputStyle: EntryInputStyle,
    onInputStyleChange: (EntryInputStyle) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (BloodPressureRecord) -> Unit
) {
    val defaultSys = initialRecord?.systolic ?: lastKnownRecord?.systolic ?: 120
    val defaultDia = initialRecord?.diastolic ?: lastKnownRecord?.diastolic ?: 80
    val defaultPulse = initialRecord?.pulse ?: lastKnownRecord?.pulse ?: 72
    val initialWeightKg = initialRecord?.weightKg ?: lastKnownRecord?.weightKg

    var systolic by remember { mutableIntStateOf(defaultSys) }
    var diastolic by remember { mutableIntStateOf(defaultDia) }
    var pulse by remember { mutableIntStateOf(defaultPulse) }

    var sysText by remember(systolic) { mutableStateOf(systolic.toString()) }
    var diaText by remember(diastolic) { mutableStateOf(diastolic.toString()) }
    var pulseText by remember(pulse) { mutableStateOf(pulse.toString()) }

    var weightText by remember(weightUnit) {
        mutableStateOf(
            initialWeightKg?.let {
                String.format(Locale.US, "%.1f", weightUnit.fromKg(it))
            } ?: ""
        )
    }

    var timestampMillis by remember {
        mutableLongStateOf(initialRecord?.timestampMillis ?: System.currentTimeMillis())
    }
    var arm by remember { mutableStateOf(initialRecord?.arm ?: MeasurementArm.LEFT) }
    var posture by remember { mutableStateOf(initialRecord?.posture ?: MeasurementPosture.SITTING) }
    var mealContext by remember { mutableStateOf(initialRecord?.mealContext ?: MealContext.NONE) }
    var medicationTaken by remember {
        mutableStateOf(initialRecord?.medicationTaken ?: lastKnownRecord?.medicationTaken ?: false)
    }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }
    var showContextExpanded by remember {
        mutableStateOf(initialRecord != null && initialRecord.notes.isNotBlank())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val zoneId = ZoneId.systemDefault()
    val currentZdt = remember(timestampMillis) {
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
    }

    val liveCategory = BpClassifier.classify(systolic, diastolic, guideline)
    val livePulsePressure = systolic - diastolic
    val liveMap = (diastolic + (systolic - diastolic) / 3.0).roundToInt()

    fun triggerSave() {
        val parsedWeightInUnit = weightText.trim().takeIf { it.isNotEmpty() }?.toFloatOrNull()
        val weightKg = parsedWeightInUnit?.let { weightUnit.toKg(it) }
        val err = BpClassifier.validateInput(
            systolic = systolic,
            diastolic = diastolic,
            pulse = pulse,
            weightKg = weightKg
        )
        if (err != null) {
            validationError = err
        } else {
            onSave(
                BloodPressureRecord(
                    id = initialRecord?.id ?: 0L,
                    timestampMillis = timestampMillis,
                    systolic = systolic,
                    diastolic = diastolic,
                    pulse = pulse,
                    weightKg = weightKg,
                    arm = arm,
                    posture = posture,
                    mealContext = mealContext,
                    medicationTaken = medicationTaken,
                    notes = notes.trim()
                )
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (initialRecord == null) "Quick Log BP" else "Edit Reading",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        // Date & Time quick pills in the top bar for instant access
                        AssistChip(
                            onClick = { showDatePicker = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = currentZdt.format(entryDateFormatter),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AssistChip(
                            onClick = { showTimePicker = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = currentZdt.format(entryTimeFormatter),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = { triggerSave() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (initialRecord == null) {
                                "Save Reading ($systolic/$diastolic mmHg • $pulse BPM)"
                            } else {
                                "Update Reading ($systolic/$diastolic mmHg)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 1. Live Classification Summary Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = liveCategory.containerColor()
                    ),
                    border = BorderStroke(1.5.dp, liveCategory.accentColor().copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$systolic / $diastolic mmHg  •  $pulse BPM",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = liveCategory.accentColor(),
                                maxLines = 1
                            )
                            Text(
                                text = "Pulse Pressure: $livePulsePressure mmHg  •  MAP: $liveMap mmHg",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF263238),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        BpCategoryBadge(category = liveCategory, guideline = guideline)
                    }
                }

                // 2. Quick Presets & Input Style Bar (Horizontally scrollable so it never wraps vertically)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EntryInputStyle.entries.forEach { style ->
                        FilterChip(
                            selected = inputStyle == style,
                            onClick = { onInputStyleChange(style) },
                            label = {
                                Text(
                                    text = when (style) {
                                        EntryInputStyle.BOTH -> "Wheel + Keypad"
                                        EntryInputStyle.WHEEL -> "Scroll Wheel"
                                        EntryInputStyle.KEYPAD -> "Keypad Only"
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                    AssistChip(
                        onClick = {
                            systolic = 120
                            diastolic = 80
                            pulse = 70
                        },
                        label = {
                            Text("Reset 120/80", maxLines = 1, softWrap = false)
                        }
                    )
                }

                // 3A. Fast Numeric Keypad Entry Row (Shown when BOTH or KEYPAD is selected)
                if (inputStyle == EntryInputStyle.BOTH || inputStyle == EntryInputStyle.KEYPAD) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Quick Keypad Entry (Type values directly)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = sysText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        sysText = digits
                                        digits.toIntOrNull()?.let { v ->
                                            if (v in 50..300) {
                                                systolic = v
                                                validationError = null
                                            }
                                        }
                                    },
                                    label = { Text("SYS", maxLines = 1, softWrap = false) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                    ),
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        color = SystolicLineColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedTextField(
                                    value = diaText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        diaText = digits
                                        digits.toIntOrNull()?.let { v ->
                                            if (v in 30..200) {
                                                diastolic = v
                                                validationError = null
                                            }
                                        }
                                    },
                                    label = { Text("DIA", maxLines = 1, softWrap = false) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                    ),
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        color = DiastolicLineColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedTextField(
                                    value = pulseText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        pulseText = digits
                                        digits.toIntOrNull()?.let { v ->
                                            if (v in 30..240) {
                                                pulse = v
                                                validationError = null
                                            }
                                        }
                                    },
                                    label = { Text("PULSE", maxLines = 1, softWrap = false) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { focusManager.clearFocus() }
                                    ),
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        color = PulseLineColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3B. Scroll Wheel Columns (Shown when BOTH or WHEEL is selected)
                if (inputStyle == EntryInputStyle.BOTH || inputStyle == EntryInputStyle.WHEEL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WheelMetricColumn(
                            title = "Systolic",
                            unit = "mmHg",
                            value = systolic,
                            range = 60..250,
                            accentColor = SystolicLineColor,
                            onValueChange = {
                                systolic = it
                                validationError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WheelMetricColumn(
                            title = "Diastolic",
                            unit = "mmHg",
                            value = diastolic,
                            range = 35..160,
                            accentColor = DiastolicLineColor,
                            onValueChange = {
                                diastolic = it
                                validationError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WheelMetricColumn(
                            title = "Pulse",
                            unit = "BPM",
                            value = pulse,
                            range = 35..210,
                            accentColor = PulseLineColor,
                            onValueChange = {
                                pulse = it
                                validationError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4. Compact Body Weight & Medication Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonitorWeight,
                                contentDescription = "Weight",
                                tint = MaterialTheme.colorScheme.secondary
                            )

                            FilledIconButton(
                                onClick = {
                                    val curr = weightText.toFloatOrNull()
                                        ?: if (weightUnit == WeightUnit.KG) 75.0f else 165.0f
                                    weightText = String.format(
                                        Locale.US,
                                        "%.1f",
                                        (curr - 0.2f).coerceAtLeast(20f)
                                    )
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Decrease weight",
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { raw ->
                                    weightText = raw.filter { it.isDigit() || it == '.' }.take(6)
                                },
                                label = {
                                    Text(
                                        "Weight (${weightUnit.symbol})",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )

                            FilledIconButton(
                                onClick = {
                                    val curr = weightText.toFloatOrNull()
                                        ?: if (weightUnit == WeightUnit.KG) 75.0f else 165.0f
                                    weightText = String.format(
                                        Locale.US,
                                        "%.1f",
                                        (curr + 0.2f).coerceAtMost(600f)
                                    )
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Increase weight",
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Instant kg / lbs toggle chip
                            AssistChip(
                                onClick = {
                                    val nextUnit = if (weightUnit == WeightUnit.KG) WeightUnit.LBS else WeightUnit.KG
                                    val currentVal = weightText.toFloatOrNull()
                                    val kgVal = currentVal?.let { weightUnit.toKg(it) }
                                    onWeightUnitChange(nextUnit)
                                    if (kgVal != null) {
                                        weightText = String.format(
                                            Locale.US,
                                            "%.1f",
                                            nextUnit.fromKg(kgVal)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = weightUnit.symbol.uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }

                        // Medication Taken row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Medication,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "BP Medication Taken Today",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = medicationTaken,
                                onCheckedChange = { medicationTaken = it }
                            )
                        }
                    }
                }

                // 5. Collapsible Optional Context & Notes Card (keeps screen super clean & fast)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showContextExpanded = !showContextExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Optional Context & Notes",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${arm.displayName} • ${posture.displayName}" +
                                        (if (mealContext != MealContext.NONE) " • ${mealContext.displayName}" else "") +
                                        (if (notes.isNotBlank()) " • Has note" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = if (showContextExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle details"
                            )
                        }

                        AnimatedVisibility(visible = showContextExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Arm",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MeasurementArm.entries.forEach { option ->
                                        FilterChip(
                                            selected = arm == option,
                                            onClick = { arm = option },
                                            label = { Text(option.displayName, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }

                                Text(
                                    text = "Body Posture",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MeasurementPosture.entries.forEach { option ->
                                        FilterChip(
                                            selected = posture == option,
                                            onClick = { posture = option },
                                            label = { Text(option.displayName, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }

                                Text(
                                    text = "Meal Context",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MealContext.entries.forEach { option ->
                                        FilterChip(
                                            selected = mealContext == option,
                                            onClick = { mealContext = option },
                                            label = { Text(option.displayName, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text("Notes / Symptoms (optional)") },
                                    placeholder = { Text("e.g., After 5 min rest, mild headache...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 3
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = timestampMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val pickedDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            val existingTime = currentZdt.toLocalTime()
                            timestampMillis = ZonedDateTime.of(pickedDate, existingTime, zoneId)
                                .toInstant()
                                .toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = currentZdt.hour,
            initialMinute = currentZdt.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Measurement Time") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val existingDate: LocalDate = currentZdt.toLocalDate()
                        val newTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        timestampMillis = ZonedDateTime.of(existingDate, newTime, zoneId)
                            .toInstant()
                            .toEpochMilli()
                        showTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
