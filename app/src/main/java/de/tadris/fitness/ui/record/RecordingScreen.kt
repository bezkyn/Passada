/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.record

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tadris.fitness.R
import de.tadris.fitness.recording.RecordingState
import de.tadris.fitness.recording.component.HeartRateComponent
import de.tadris.fitness.util.unit.DistanceUnitUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InfoSlotsGrid(
    slots: List<InfoSlot>,
    recordingState: RecordingState,
    onSlotClick: (slot: Int, isLongClick: Boolean) -> Unit,
) {
    // Grade 2x2 de cartões: linha de cima = 0,1; de baixo = 2,3. Toque troca o dado, toque longo abre opções.
    val accents = listOf(
        de.tadris.fitness.ui.theme.PassadaTheme.colors.distance,
        de.tadris.fitness.ui.theme.PassadaTheme.colors.pace,
        de.tadris.fitness.ui.theme.PassadaTheme.colors.speed,
        de.tadris.fitness.ui.theme.PassadaTheme.colors.energy,
    )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
        for (row in 0..1) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                for (slot in (row * 2)..(row * 2 + 1)) {
                    val info = slots.getOrNull(slot)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .combinedClickable(
                                onClick = { onSlotClick(slot, false) },
                                onLongClick = { onSlotClick(slot, true) }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        InfoSlotCell(info, accents[slot])
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoSlotCell(info: InfoSlot?, accent: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(de.tadris.fitness.ui.components.SkewShape(12f, 1.dp)).background(accent))
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
            de.tadris.fitness.ui.components.PassadaLabel(info?.title ?: "")
        }
        de.tadris.fitness.ui.components.MetricNumber(
            value = info?.value ?: "",
            style = de.tadris.fitness.ui.theme.PassadaType.numberL.copy(fontSize = 30.sp, lineHeight = 30.sp),
        )
    }
}

@Composable
fun RecordingTimeDisplay(activeDuration: Long, distanceUnitUtils: DistanceUnitUtils) {
    Text(
        text = distanceUnitUtils.getHourMinuteSecondTime(activeDuration),
        style = de.tadris.fitness.ui.theme.PassadaType.numberXL,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun HrStatusIcon(connectionState: HeartRateComponent.HeartRateConnectionState) {
    Icon(
        painter = painterResource(connectionState.iconRes),
        contentDescription = null,
        tint = colorResource(connectionState.colorRes),
        modifier = Modifier.size(24.dp),
    )
}

@Composable
fun AutoStartOverlay(
    autoStartState: AutoStartUiState,
    distanceUnitUtils: DistanceUnitUtils,
    onAbort: () -> Unit,
) {
    if (autoStartState == AutoStartUiState.Idle) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            when (autoStartState) {
                is AutoStartUiState.Countdown -> {
                    val text = if (autoStartState.remainingS > 60) {
                        distanceUnitUtils.getMinuteSecondTime(autoStartState.remainingMs)
                    } else {
                        "${autoStartState.remainingS}s"
                    }
                    Text(
                        text = text,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.autoStartCountdownMsg),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
                is AutoStartUiState.WaitingForGps -> {
                    Text(
                        text = stringResource(R.string.autoStartCountdownMsgGps),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontSize = 18.sp,
                    )
                }
                is AutoStartUiState.WaitingForMove -> {
                    Text(
                        text = stringResource(R.string.autoStartCountdownMsgMove),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontSize = 18.sp,
                    )
                }
                else -> {}
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onAbort) {
                Text(stringResource(R.string.cancel))
            }
        }
    }
}

@Composable
fun StopConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stopRecordingQuestion).uppercase()) },
        text = { Text(stringResource(R.string.stopRecordingQuestionMessage)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.stop))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.continue_))
            }
        }
    )
}

@Composable
fun CommentDialog(onConfirm: (String) -> Unit, existingComment: String = "") {
    var comment by rememberSaveable() { mutableStateOf(existingComment) }
    AlertDialog(
        onDismissRequest = { onConfirm(comment) },
        title = { Text(stringResource(R.string.enterComment).uppercase()) },
        text = {
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(comment) }) {
                Text(stringResource(R.string.okay))
            }
        },
    )
}
