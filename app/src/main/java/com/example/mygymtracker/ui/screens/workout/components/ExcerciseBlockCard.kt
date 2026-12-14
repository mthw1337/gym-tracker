package com.example.mygymtracker.ui.screens.workout.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.preferences.UnitSystem
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.ui.screens.workout.ExerciseBlockDraft
import com.example.mygymtracker.util.UnitConverter

@Composable
fun ExerciseBlockCard(
    block: ExerciseBlockDraft,
    unitSystem: UnitSystem,
    onToggleCollapse: () -> Unit,
    onRemoveBlock: () -> Unit,
    onEditNote: () -> Unit,
    onFillLastSession: () -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onUpdateSet: (Int, String?, String?) -> Unit,
    onCopyPrevSet: (Int) -> Unit,
    onAddDrop: (Int) -> Unit,
    onRemoveDrop: (Int, Int) -> Unit,
    onUpdateDrop: (Int, Int, String?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val unit = UnitConverter.weightUnit(unitSystem)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (block.isCollapsed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    block.personalBestSet?.let { pb ->
                        Text(
                            text = "PB: ${UnitConverter.formatWeightNumber(pb.weightKg, unitSystem)}$unit×${pb.reps}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(onClick = onToggleCollapse) {
                    Icon(
                        imageVector = if (block.isCollapsed) Icons.Default.ExpandMore else Icons.Default.CheckCircle,
                        contentDescription = if (block.isCollapsed) strings.expandExerciseDesc else strings.collapseExerciseDesc,
                        tint = if (block.isCollapsed) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (!block.isCollapsed) {
                    IconButton(onClick = onEditNote) {
                        Icon(Icons.Default.EditNote, contentDescription = strings.editNoteDesc)
                    }
                    IconButton(onClick = onRemoveBlock) {
                        Icon(Icons.Default.Delete, contentDescription = strings.removeExerciseDesc)
                    }
                }
            }

            if (block.isCollapsed) {
                val filledSetsSummary = block.sets.mapNotNull { set ->
                    val w = set.weightInput.trim()
                    val r = set.repsInput.trim()
                    if (w.isNotEmpty() && r.isNotEmpty()) {
                        val validDrops = set.drops.filter {
                            it.weightInput.trim().isNotEmpty() && it.repsInput.trim().isNotEmpty()
                        }
                        if (validDrops.isEmpty()) {
                            "$w$unit×$r"
                        } else {
                            val dStr = validDrops.joinToString("→") { "${it.weightInput.trim()}$unit×${it.repsInput.trim()}" }
                            "$w$unit×$r→$dStr"
                        }
                    } else null
                }
                Text(
                    text = if (filledSetsSummary.isNotEmpty()) {
                        "${strings.finishedSummaryPrefix} • ${filledSetsSummary.joinToString(" | ")}"
                    } else {
                        "${strings.finishedSummaryPrefix} • ${strings.finishedExpandHint}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (block.exercise.notes.isNotBlank()) {
                    Text(
                        text = "${strings.notePrefix}: ${block.exercise.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (block.previousSets.isNotEmpty()) {
                    val bySetNum = block.previousSets.groupBy { it.setNumber }.toSortedMap()
                    val prevText = bySetNum.values.joinToString(" | ") { entries ->
                        val main = entries.find { !it.isDropSet } ?: entries.first()
                        val dropCount = entries.count { it.isDropSet }
                        val base = "${UnitConverter.formatWeightNumber(main.weightKg, unitSystem)}$unit×${main.reps}"
                        if (dropCount > 0) "$base (+${dropCount} drop)" else base
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.lastSessionPrefix}: $prevText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onFillLastSession) {
                            Icon(Icons.Default.History, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.fillLastSession)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                block.sets.forEachIndexed { index, setDraft ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.width(22.dp)
                            )
                            OutlinedTextField(
                                value = setDraft.weightInput,
                                onValueChange = { onUpdateSet(index, it, null) },
                                label = { Text("${strings.weightLabel} ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = setDraft.repsInput,
                                onValueChange = { onUpdateSet(index, null, it) },
                                label = { Text(strings.repsLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (index > 0) {
                                IconButton(
                                    onClick = { onCopyPrevSet(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = strings.copyPrevSetDesc,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(36.dp))
                            }
                            if (block.sets.size > 1) {
                                IconButton(
                                    onClick = { onRemoveSet(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.removeSetDesc,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        setDraft.drops.forEachIndexed { dropIndex, dropDraft ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "↳",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                OutlinedTextField(
                                    value = dropDraft.weightInput,
                                    onValueChange = { onUpdateDrop(index, dropIndex, it, null) },
                                    label = { Text("${strings.dropWeightLabel} ($unit)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = dropDraft.repsInput,
                                    onValueChange = { onUpdateDrop(index, dropIndex, null, it) },
                                    label = { Text(strings.dropRepsLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveDrop(index, dropIndex) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.removeDropDesc,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            TextButton(
                                onClick = { onAddDrop(index) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = strings.addDropButton,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onAddSet) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addSetButton)
                    }
                    OutlinedButton(onClick = onToggleCollapse) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.finishExerciseButton)
                    }
                }
            }
        }
    }
}