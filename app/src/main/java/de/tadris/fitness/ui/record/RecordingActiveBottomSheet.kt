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

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.recording.event.RecordingState
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.unit.DistanceUnitUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Parte de baixo da gravação (proposta, páginas 26 e 27): tag de estado e tipo, cronômetro de 84 sp,
 * quatro cartões de métrica e os controles (bloquear, pausar, mapa) ou, pausado, Retomar e Finalizar.
 */
@Composable
fun RecordingActiveBottomSheet(
    activeDuration: Long,
    infoSlots: List<InfoSlot>,
    recordingState: RecordingState,
    distanceUnitUtils: DistanceUnitUtils,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onSlotClick: (slot: Int, isLongClick: Boolean) -> Unit,
    workoutTypeTitle: String = "",
    onLock: () -> Unit = {},
    onToggleMap: () -> Unit = {},
) {
    val pc = PassadaTheme.colors
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val paused = recordingState == RecordingState.MANUAL_PAUSE || recordingState == RecordingState.AUTO_PAUSE
    val haptic = LocalHapticFeedback.current

    Column(
        Modifier.fillMaxSize().background(pc.bg).padding(horizontal = 16.dp).padding(bottom = nav + 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (paused) PassadaTag(stringResource(R.string.paused_state), icon = painterResource(R.drawable.ph_pause_fill))
            else PassadaTag(stringResource(R.string.recording_state), container = Brand.Coral, content = Color.White, icon = painterResource(R.drawable.ic_record_24dp))
            if (workoutTypeTitle.isNotEmpty()) Text(workoutTypeTitle, style = MaterialTheme.typography.bodyMedium, color = pc.muted)
        }
        Text(
            distanceUnitUtils.getHourMinuteSecondTime(activeDuration).removePrefix("0:"),
            style = PassadaType.display, color = pc.ink, textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.moving_time), style = MaterialTheme.typography.bodySmall, color = pc.muted)
        Spacer(Modifier.height(14.dp))
        InfoSlotsGrid(slots = infoSlots, recordingState = recordingState, onSlotClick = onSlotClick)
        Spacer(Modifier.weight(1f))

        if (paused) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(16.dp)).background(Brand.Lime)
                        .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onPauseResume() },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ph_play_fill), null, tint = Brand.Ink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.recording_resume).uppercase(), style = PassadaType.title2, color = Brand.Ink)
                }
                HoldToFinishButton(onStop, Modifier.weight(1f))
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                SquareControl(R.drawable.ph_lock, stringResource(R.string.lock_screen), onLock)
                val pauseLabel = stringResource(R.string.recording_pause)
                Box(
                    Modifier.size(92.dp, 76.dp)
                        .shadow(14.dp, SkewShape(10f, 18.dp), ambientColor = Brand.Coral, spotColor = Brand.Coral)
                        .clip(SkewShape(10f, 18.dp)).background(Brand.Coral)
                        .semantics { contentDescription = pauseLabel }
                        .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onPauseResume() },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ph_pause_fill), null, tint = Color.White, modifier = Modifier.size(34.dp)) }
                SquareControl(R.drawable.ph_map, stringResource(R.string.workoutRoute), onToggleMap)
            }
        }
    }
}

@Composable
private fun SquareControl(icon: Int, label: String, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    Box(
        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(16.dp))
            .semantics { contentDescription = label }.clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(icon), null, tint = pc.ink, modifier = Modifier.size(22.dp)) }
}

/** "Finalizar": segure por 2 s para confirmar; a borda vai se preenchendo em coral. */
@Composable
fun HoldToFinishButton(onStop: () -> Unit, modifier: Modifier = Modifier) {
    val pc = PassadaTheme.colors
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentOnStop by rememberUpdatedState(onStop)
    val haptic = LocalHapticFeedback.current
    var pressing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(pressing) { if (pressing) while (true) { delay(100); haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) } }

    Box(
        modifier.height(64.dp).clip(RoundedCornerShape(16.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressing = true
                    val job = scope.launch {
                        progress.animateTo(1f, tween(2000, easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnStop()
                    }
                    tryAwaitRelease()
                    pressing = false
                    if (job.isActive) {
                        job.cancel()
                        if (progress.value < 0.3f) Toast.makeText(context, R.string.recording_hold_to_stop, Toast.LENGTH_SHORT).show()
                        scope.launch { progress.animateTo(0f, tween(200)) }
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawRect(Brand.Coral.copy(alpha = 0.22f), size = size.copy(width = size.width * progress.value)) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ph_flag_fill), null, tint = pc.coralText, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.finish).uppercase(), style = PassadaType.title2, color = pc.coralText)
            }
            Text(stringResource(R.string.hold_to_confirm), style = MaterialTheme.typography.labelSmall, color = pc.muted)
        }
    }
}
