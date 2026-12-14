package com.example.mygymtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.util.RestTimerManager

@Composable
fun RestTimerBar(
    timerManager: RestTimerManager,
    modifier: Modifier = Modifier
) {
    val state by timerManager.state.collectAsState()
    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60
    val timeText = String.format("%02d:%02d", minutes, seconds)

    val containerColor = when {
        state.isFinished -> MaterialTheme.colorScheme.primaryContainer
        state.isRunning -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        if (state.isCollapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.isFinished) "KONIEC PRZERWY!" else "Stoper: $timeText",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (state.isRunning) timerManager.pause() else timerManager.start()
                        }
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.isRunning) "Pauza" else "Start"
                        )
                    }
                    IconButton(onClick = { timerManager.toggleCollapsed() }) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = "Pokaż stoper"
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (state.isFinished) "KONIEC PRZERWY!" else "Stoper przerwy",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { timerManager.toggleSound() }) {
                            Icon(
                                imageVector = if (state.isSoundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = if (state.isSoundEnabled) "Wycisz dźwięk" else "Włącz dźwięk",
                                tint = if (state.isSoundEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                }
                            )
                        }

                        IconButton(onClick = { timerManager.toggleVibration() }) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = if (state.isVibrationEnabled) "Wyłącz wibracje" else "Włącz wibracje",
                                modifier = Modifier.alpha(if (state.isVibrationEnabled) 1f else 0.35f),
                                tint = if (state.isVibrationEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        IconButton(
                            onClick = {
                                if (state.isRunning) timerManager.pause() else timerManager.start()
                            }
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isRunning) "Pauza" else "Start"
                            )
                        }

                        IconButton(onClick = { timerManager.reset() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset"
                            )
                        }

                        IconButton(onClick = { timerManager.toggleCollapsed() }) {
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = "Schowaj stoper"
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(60, 90, 120, 180).forEach { preset ->
                        FilterChip(
                            selected = state.totalSeconds == preset && state.isRunning,
                            onClick = { timerManager.startPreset(preset) },
                            label = { Text("${preset}s") }
                        )
                    }
                    OutlinedButton(
                        onClick = { timerManager.addSeconds(15) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+15s")
                    }
                }
            }
        }
    }
}