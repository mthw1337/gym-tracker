package com.example.mygymtracker.ui.screens.workout.components

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.SessionWithSets
import com.example.mygymtracker.data.local.WorkoutSetEntity
import com.example.mygymtracker.data.preferences.UnitSystem
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.util.UnitConverter
import java.text.SimpleDateFormat
import java.util.Date

private fun formatSetLineWithDrops(
    entries: List<WorkoutSetEntity>,
    unitSystem: UnitSystem
): String {
    val unit = UnitConverter.weightUnit(unitSystem)
    val sorted = entries.sortedBy { it.dropOrder }
    val main = sorted.find { !it.isDropSet } ?: sorted.first()
    val drops = sorted.filter { it.isDropSet }
    val mainStr = "${UnitConverter.formatWeightNumber(main.weightKg, unitSystem)}$unit × ${main.reps}"
    return if (drops.isEmpty()) {
        mainStr
    } else {
        val dropsStr = drops.joinToString(" → ") {
            "drop ${UnitConverter.formatWeightNumber(it.weightKg, unitSystem)}$unit × ${it.reps}"
        }
        "$mainStr → $dropsStr"
    }
}

@Composable
fun WorkoutHistoryTab(
    history: List<SessionWithSets>,
    allExercises: List<ExerciseEntity>,
    unitSystem: UnitSystem,
    dateFormatter: SimpleDateFormat,
    onEditSession: (SessionWithSets) -> Unit,
    onDeleteSession: (SessionWithSets) -> Unit
) {
    val strings = LocalAppStrings.current
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }

    var selectedHistorySession by remember { mutableStateOf<SessionWithSets?>(null) }
    var sessionPendingDeletion by remember { mutableStateOf<SessionWithSets?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (history.isEmpty()) {
            item {
                Text(
                    text = strings.noSavedWorkouts,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(history, key = { it.session.id }) { sessionItem ->
            val exerciseCount = remember(sessionItem.sets) {
                sessionItem.sets.map { it.exerciseOrder to it.exerciseId }.distinct().size
            }
            val mainSetCount = remember(sessionItem.sets) {
                sessionItem.sets.count { !it.isDropSet }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedHistorySession = sessionItem }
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
                            text = "${sessionItem.workoutType.name} • ${dateFormatter.format(Date(sessionItem.session.dateMillis))}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${strings.exercisesCountLabel}: $exerciseCount • ${strings.setsCountLabel}: $mainSetCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sessionItem.session.notes.isNotBlank()) {
                            Text(
                                text = sessionItem.session.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = { onEditSession(sessionItem) }) {
                        Icon(Icons.Default.Edit, contentDescription = strings.edit)
                    }
                    IconButton(onClick = { sessionPendingDeletion = sessionItem }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    selectedHistorySession?.let { sessionItem ->
        AlertDialog(
            onDismissRequest = { selectedHistorySession = null },
            title = {
                Column {
                    Text(
                        text = "${sessionItem.workoutType.name} • ${dateFormatter.format(Date(sessionItem.session.dateMillis))}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (sessionItem.session.notes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sessionItem.session.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val grouped = sessionItem.sets
                        .sortedWith(compareBy({ it.exerciseOrder }, { it.setNumber }, { it.dropOrder }))
                        .groupBy { it.exerciseOrder to it.exerciseId }

                    grouped.forEach { (key, sets) ->
                        val exName = exerciseMap[key.second]?.name ?: "Exercise #${key.second}"
                        val bySetNum = sets.groupBy { it.setNumber }.toSortedMap()

                        Column {
                            Text(
                                text = exName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            bySetNum.forEach { (setNum, entries) ->
                                Text(
                                    text = "$setNum. ${formatSetLineWithDrops(entries, unitSystem)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditSession(sessionItem)
                        selectedHistorySession = null
                    }
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.edit)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedHistorySession = null }) {
                    Text(strings.close)
                }
            }
        )
    }

    sessionPendingDeletion?.let { sessionItem ->
        AlertDialog(
            onDismissRequest = { sessionPendingDeletion = null },
            title = { Text(strings.deleteWorkoutTitle) },
            text = {
                Text(
                    strings.deleteWorkoutConfirm(
                        sessionItem.workoutType.name,
                        dateFormatter.format(Date(sessionItem.session.dateMillis))
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(sessionItem)
                        if (selectedHistorySession?.session?.id == sessionItem.session.id) {
                            selectedHistorySession = null
                        }
                        sessionPendingDeletion = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionPendingDeletion = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}