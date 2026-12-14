package com.example.mygymtracker.ui.screens.workout.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.WorkoutTypeWithMuscleGroups
import com.example.mygymtracker.ui.i18n.LocalAppStrings

private val FavoriteStarColor = Color(0xFFFFB300)

@Composable
fun AddExerciseDialog(
    activeExercises: List<ExerciseWithMuscleGroups>,
    muscleGroups: List<MuscleGroupEntity>,
    selectedWorkoutType: WorkoutTypeWithMuscleGroups?,
    onSelectExercise: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<Long?>(null) }

    val targetGroupIds = remember(selectedWorkoutType) {
        selectedWorkoutType?.muscleGroups?.map { it.id }?.toSet() ?: emptySet()
    }

    val (suggestedGroups, otherGroups) = remember(muscleGroups, targetGroupIds) {
        if (targetGroupIds.isEmpty()) {
            emptyList<MuscleGroupEntity>() to muscleGroups
        } else {
            muscleGroups.partition { targetGroupIds.contains(it.id) }
        }
    }
    val orderedMuscleGroups = remember(suggestedGroups, otherGroups) {
        suggestedGroups + otherGroups
    }

    val favoriteFirstComparator = remember {
        compareByDescending<ExerciseWithMuscleGroups> { it.exercise.isFavorite }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.exercise.name }
    }

    val matchingSearchExercises = remember(activeExercises, searchQuery, favoriteFirstComparator) {
        activeExercises
            .filter { it.exercise.name.contains(searchQuery, ignoreCase = true) }
            .sortedWith(favoriteFirstComparator)
    }

    val ungroupedExercises = remember(matchingSearchExercises) {
        matchingSearchExercises.filter { it.muscleGroups.isEmpty() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chooseExerciseTitle) },
        text = {
            Column {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.searchExerciseHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGroupId == null,
                            onClick = { selectedGroupId = null },
                            label = { Text(strings.all) }
                        )
                    }
                    items(orderedMuscleGroups, key = { it.id }) { group ->
                        FilterChip(
                            selected = selectedGroupId == group.id,
                            onClick = { selectedGroupId = group.id },
                            label = { Text(strings.localizeMuscleGroup(group.name)) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    if (selectedGroupId != null) {
                        val selectedGroup = muscleGroups.find { it.id == selectedGroupId }
                        if (selectedGroup != null) {
                            val matching = matchingSearchExercises.filter { item ->
                                item.muscleGroups.any { it.id == selectedGroup.id }
                            }
                            addCategorySection(
                                groupTitle = strings.localizeMuscleGroup(selectedGroup.name),
                                groupId = selectedGroup.id,
                                exercises = matching,
                                isPrimaryHighlight = true,
                                onSelectExercise = onSelectExercise
                            )
                        }
                    } else {
                        val visibleSuggestedGroups = suggestedGroups.filter { group ->
                            matchingSearchExercises.any { ex -> ex.muscleGroups.any { it.id == group.id } }
                        }
                        if (visibleSuggestedGroups.isNotEmpty()) {
                            item(key = "dlg_section_suggested") {
                                Text(
                                    text = "${strings.suggestedForLabel}: ${selectedWorkoutType?.workoutType?.name ?: ""}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            visibleSuggestedGroups.forEach { group ->
                                val matching = matchingSearchExercises.filter { item ->
                                    item.muscleGroups.any { it.id == group.id }
                                }
                                addCategorySection(
                                    groupTitle = strings.localizeMuscleGroup(group.name),
                                    groupId = group.id,
                                    exercises = matching,
                                    isPrimaryHighlight = true,
                                    onSelectExercise = onSelectExercise
                                )
                            }
                        }

                        val visibleOtherGroups = otherGroups.filter { group ->
                            matchingSearchExercises.any { ex -> ex.muscleGroups.any { it.id == group.id } }
                        }
                        if (visibleOtherGroups.isNotEmpty()) {
                            if (visibleSuggestedGroups.isNotEmpty()) {
                                item(key = "dlg_section_other") {
                                    Text(
                                        text = strings.otherMuscleGroupsLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                                    )
                                }
                            }
                            visibleOtherGroups.forEach { group ->
                                val matching = matchingSearchExercises.filter { item ->
                                    item.muscleGroups.any { it.id == group.id }
                                }
                                addCategorySection(
                                    groupTitle = strings.localizeMuscleGroup(group.name),
                                    groupId = group.id,
                                    exercises = matching,
                                    isPrimaryHighlight = visibleSuggestedGroups.isEmpty(),
                                    onSelectExercise = onSelectExercise
                                )
                            }
                        }

                        if (ungroupedExercises.isNotEmpty()) {
                            item(key = "dlg_header_ungrouped") {
                                Text(
                                    text = strings.otherExercisesLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                )
                            }
                            items(
                                items = ungroupedExercises,
                                key = { "dlg_ungrouped_ex_${it.exercise.id}" }
                            ) { item ->
                                ExerciseDialogRow(
                                    item = item,
                                    onSelect = { onSelectExercise(item.exercise) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

private fun LazyListScope.addCategorySection(
    groupTitle: String,
    groupId: Long,
    exercises: List<ExerciseWithMuscleGroups>,
    isPrimaryHighlight: Boolean,
    onSelectExercise: (ExerciseEntity) -> Unit
) {
    if (exercises.isEmpty()) return
    item(key = "dlg_header_$groupId") {
        Text(
            text = groupTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isPrimaryHighlight) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
        )
    }
    items(
        items = exercises,
        key = { "dlg_grp_${groupId}_ex_${it.exercise.id}" }
    ) { item ->
        ExerciseDialogRow(
            item = item,
            onSelect = { onSelectExercise(item.exercise) }
        )
    }
}

@Composable
private fun ExerciseDialogRow(
    item: ExerciseWithMuscleGroups,
    onSelect: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.exercise.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = FavoriteStarColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = item.exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.exercise.isFavorite) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (item.muscleGroups.size > 1) {
                Text(
                    text = item.muscleGroups.joinToString(" • ") { strings.localizeMuscleGroup(it.name) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (item.exercise.notes.isNotBlank()) {
                Text(
                    text = item.exercise.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}