package com.example.mygymtracker.ui.screens.measurements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.preferences.AppLanguage
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.ui.components.SettingsGearButton
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.util.UnitConverter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DatePickerTarget {
    WEIGHT,
    CIRCUMFERENCE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementsScreen(
    viewModel: MeasurementsViewModel,
    appPreferences: AppPreferences
) {
    val strings = LocalAppStrings.current
    val settings by appPreferences.state.collectAsState()
    val isPolish = settings.language == AppLanguage.POLISH
    val unitSystem = settings.unitSystem
    val weightUnit = UnitConverter.weightUnit(unitSystem)
    val lengthUnit = UnitConverter.lengthUnit(unitSystem)

    val weightForm by viewModel.weightForm.collectAsState()
    val circForm by viewModel.circumferenceForm.collectAsState()
    val measurements by viewModel.measurements.collectAsState()
    val message by viewModel.message.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeDatePicker by remember { mutableStateOf<DatePickerTarget?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isPolish) "Waga i Obwody" else "Weight & Measurements") },
                actions = { SettingsGearButton(appPreferences = appPreferences) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isPolish) "Waga" else "Weight") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isPolish) "Obwody" else "Circumferences") }
                )
            }

            if (selectedTab == 0) {
                val weightHistory = remember(measurements) {
                    measurements.filter { it.weightKg != null }
                }
                val isWeightInvalid = weightForm.showValidationErrors &&
                        (weightForm.weightInput.replace(',', '.').toDoubleOrNull()?.let { it <= 0.0 } ?: true)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.dateLabel}: ${dateFormatter.format(Date(weightForm.dateMillis))}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedButton(onClick = { activeDatePicker = DatePickerTarget.WEIGHT }) {
                                        Icon(Icons.Default.DateRange, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isPolish) "Zmień" else "Change")
                                    }
                                }

                                OutlinedTextField(
                                    value = weightForm.weightInput,
                                    onValueChange = { viewModel.updateWeightInput(it) },
                                    label = { Text("${strings.bodyWeightLabel} ($weightUnit)") },
                                    isError = isWeightInvalid,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = { viewModel.saveWeight(unitSystem) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isPolish) "Zapisz wagę" else "Save weight")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isPolish) "Historia pomiarów wagi" else "Weight history",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (weightHistory.isEmpty()) {
                        item {
                            Text(
                                text = if (isPolish) "Brak zapisanych pomiarów wagi." else "No weight measurements saved yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(weightHistory, key = { "w_${it.id}" }) { m ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = dateFormatter.format(Date(m.dateMillis)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    m.weightKg?.let { wKg ->
                                        Text(
                                            text = UnitConverter.formatWeightWithUnit(wKg, unitSystem),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteWeightEntry(m) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = if (isPolish) "Usuń wpis wagi" else "Delete weight entry"
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val circHistory = remember(measurements) {
                    measurements.filter {
                        it.thighCm != null ||
                                it.abdomenCm != null ||
                                it.chestCm != null ||
                                it.armCm != null ||
                                it.calfCm != null ||
                                it.glutesCm != null
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.dateLabel}: ${dateFormatter.format(Date(circForm.dateMillis))}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedButton(onClick = { activeDatePicker = DatePickerTarget.CIRCUMFERENCE }) {
                                        Icon(Icons.Default.DateRange, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isPolish) "Zmień" else "Change")
                                    }
                                }

                                Text(
                                    text = strings.circumferencesOptionalHint,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = circForm.thighInput,
                                        onValueChange = { viewModel.updateThigh(it) },
                                        label = { Text("${strings.thighLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = circForm.abdomenInput,
                                        onValueChange = { viewModel.updateAbdomen(it) },
                                        label = { Text("${strings.abdomenLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = circForm.chestInput,
                                        onValueChange = { viewModel.updateChest(it) },
                                        label = { Text("${strings.chestLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = circForm.armInput,
                                        onValueChange = { viewModel.updateArm(it) },
                                        label = { Text("${strings.armLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = circForm.calfInput,
                                        onValueChange = { viewModel.updateCalf(it) },
                                        label = { Text("${strings.calfLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = circForm.glutesInput,
                                        onValueChange = { viewModel.updateGlutes(it) },
                                        label = { Text("${strings.glutesLabel} ($lengthUnit)") },
                                        isError = circForm.showValidationErrors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = { viewModel.saveCircumferences(unitSystem) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isPolish) "Zapisz obwody" else "Save circumferences")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isPolish) "Historia obwodów" else "Circumference history",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (circHistory.isEmpty()) {
                        item {
                            Text(
                                text = if (isPolish) "Brak zapisanych pomiarów obwodów." else "No circumference measurements saved yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(circHistory, key = { "c_${it.id}" }) { m ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dateFormatter.format(Date(m.dateMillis)),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val parts = buildList {
                                        m.thighCm?.let { add("${strings.thighLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                        m.abdomenCm?.let { add("${strings.abdomenLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                        m.chestCm?.let { add("${strings.chestLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                        m.armCm?.let { add("${strings.armLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                        m.calfCm?.let { add("${strings.calfLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                        m.glutesCm?.let { add("${strings.glutesLabel}: ${UnitConverter.formatLengthWithUnit(it, unitSystem)}") }
                                    }
                                    Text(
                                        text = parts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCircumferenceEntry(m) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = if (isPolish) "Usuń wpis obwodów" else "Delete circumference entry"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeDatePicker?.let { target ->
        val initialMillis = when (target) {
            DatePickerTarget.WEIGHT -> weightForm.dateMillis
            DatePickerTarget.CIRCUMFERENCE -> circForm.dateMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        when (target) {
                            DatePickerTarget.WEIGHT -> viewModel.updateWeightDate(millis)
                            DatePickerTarget.CIRCUMFERENCE -> viewModel.updateCircumferenceDate(millis)
                        }
                    }
                    activeDatePicker = null
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}