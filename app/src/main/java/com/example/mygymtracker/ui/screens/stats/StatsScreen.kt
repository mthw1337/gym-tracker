package com.example.mygymtracker.ui.screens.stats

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.ui.components.SettingsGearButton
import com.example.mygymtracker.ui.components.VicoLineChart
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.util.BodyMetric
import com.example.mygymtracker.util.ExerciseMetric
import com.example.mygymtracker.util.StatsCalculator
import com.example.mygymtracker.util.WeightAggregation
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    appPreferences: AppPreferences
) {
    val strings = LocalAppStrings.current
    val settings by appPreferences.state.collectAsState()
    val unitSystem = settings.unitSystem

    val exercises by viewModel.allExercises.collectAsState()
    val selectedExId by viewModel.selectedExerciseId.collectAsState()
    val selectedExMetric by viewModel.selectedExerciseMetric.collectAsState()
    val exerciseSets by viewModel.selectedExerciseSets.collectAsState()

    val measurements by viewModel.allMeasurementsAsc.collectAsState()
    val selectedBodyMetric by viewModel.selectedBodyMetric.collectAsState()
    val selectedWeightAgg by viewModel.selectedWeightAggregation.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(exercises) {
        if (selectedExId == null && exercises.isNotEmpty()) {
            viewModel.selectExercise(exercises.first().id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.statsTopBarTitle) },
                actions = { SettingsGearButton(appPreferences = appPreferences) }
            )
        }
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
                    text = { Text(strings.tabStrengthProgress) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.tabWeightAndMeasurements) }
                )
            }

            if (selectedTab == 0) {
                val selectedExercise = exercises.find { it.id == selectedExId }
                val exUnit = selectedExMetric.unitFor(unitSystem)
                val chartPoints = remember(exerciseSets, selectedExMetric, unitSystem) {
                    StatsCalculator.buildExerciseChartPoints(exerciseSets, selectedExMetric, unitSystem)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedExercise?.name ?: strings.selectExerciseLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.exerciseSingleLabel) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                exercises.forEach { ex ->
                                    DropdownMenuItem(
                                        text = { Text(ex.name) },
                                        onClick = {
                                            viewModel.selectExercise(ex.id)
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExerciseMetric.entries.forEach { metric ->
                                FilterChip(
                                    selected = selectedExMetric == metric,
                                    onClick = { viewModel.selectExerciseMetric(metric) },
                                    label = { Text(strings.localizeExerciseMetric(metric)) }
                                )
                            }
                        }
                    }

                    item {
                        VicoLineChart(points = chartPoints, unit = exUnit)
                    }

                    if (chartPoints.isNotEmpty()) {
                        val best = chartPoints.maxOf { it.value }
                        val latest = chartPoints.last().value
                        val first = chartPoints.first().value
                        val diff = latest - first

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatSummaryCard(
                                    title = strings.bestSetLabel,
                                    value = String.format(Locale.getDefault(), "%.1f %s", best, exUnit),
                                    modifier = Modifier.weight(1f)
                                )
                                StatSummaryCard(
                                    title = strings.latestResultLabel,
                                    value = String.format(Locale.getDefault(), "%.1f %s", latest, exUnit),
                                    modifier = Modifier.weight(1f)
                                )
                                StatSummaryCard(
                                    title = strings.changeLabel,
                                    value = String.format(Locale.getDefault(), "%+.1f %s", diff, exUnit),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                val bodyUnit = selectedBodyMetric.unitFor(unitSystem)
                val bodyPoints = remember(measurements, selectedBodyMetric, selectedWeightAgg, unitSystem) {
                    StatsCalculator.buildBodyChartPoints(measurements, selectedBodyMetric, selectedWeightAgg, unitSystem)
                }
                val avg7Days = remember(measurements, unitSystem) {
                    StatsCalculator.calculateRecentWeightAverage(measurements, 7, unitSystem)
                }
                val avg30Days = remember(measurements, unitSystem) {
                    StatsCalculator.calculateRecentWeightAverage(measurements, 30, unitSystem)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BodyMetric.entries.forEach { metric ->
                                FilterChip(
                                    selected = selectedBodyMetric == metric,
                                    onClick = { viewModel.selectBodyMetric(metric) },
                                    label = { Text(strings.localizeBodyMetric(metric)) }
                                )
                            }
                        }
                    }

                    if (selectedBodyMetric == BodyMetric.WEIGHT) {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WeightAggregation.entries.forEach { agg ->
                                    FilterChip(
                                        selected = selectedWeightAgg == agg,
                                        onClick = { viewModel.selectWeightAggregation(agg) },
                                        label = { Text(strings.localizeWeightAggregation(agg)) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        VicoLineChart(points = bodyPoints, unit = bodyUnit)
                    }

                    if (selectedBodyMetric == BodyMetric.WEIGHT) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatSummaryCard(
                                    title = strings.avg7DaysLabel,
                                    value = avg7Days?.let { "$it $bodyUnit" } ?: "—",
                                    modifier = Modifier.weight(1f)
                                )
                                StatSummaryCard(
                                    title = strings.avg30DaysLabel,
                                    value = avg30Days?.let { "$it $bodyUnit" } ?: "—",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (bodyPoints.isNotEmpty()) {
                        val first = bodyPoints.first().value
                        val latest = bodyPoints.last().value
                        val diff = latest - first
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatSummaryCard(
                                    title = strings.latestResultLabel,
                                    value = String.format(Locale.getDefault(), "%.1f %s", latest, bodyUnit),
                                    modifier = Modifier.weight(1f)
                                )
                                StatSummaryCard(
                                    title = strings.totalChangeLabel,
                                    value = String.format(Locale.getDefault(), "%+.1f %s", diff, bodyUnit),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}