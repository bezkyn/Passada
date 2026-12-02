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

import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.recording.GpsState
import de.tadris.fitness.recording.RecordingState
import de.tadris.fitness.recording.StartReason
import de.tadris.fitness.recording.StopReason
import de.tadris.fitness.recording.autostart.AutoStartCancelEvent
import org.greenrobot.eventbus.EventBus

/**
 * @param onFinish Back navigation call
 * @param onOpenSettings Navigate to settings screen
 * @param onManageIntervalSets Navigate to edit intervals screen
 */
@Composable
fun RecordingScaffold(
    vm: RecordingViewModel,
    canStart: Boolean = true,
    gpsState: GpsState = GpsState.SIGNAL_GOOD,
    onFinish: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onManageIntervalSets: () -> Unit = {},
    onAutoStartCustomDelay: (() -> Unit)? = null,
    onAutoStartWaitForGps: (() -> Unit)? = null,
    onAutoStartOnMove: (() -> Unit)? = null,
    mainContent: @Composable BoxScope.() -> Unit,
    mapOverlays: @Composable BoxScope.() -> Unit = {},
) {
    val context = LocalContext.current

    val recordingState by vm.recordingState.collectAsState()
    val values by vm.values.collectAsState()
    val hrConnectionState by vm.hrConnectionState.collectAsState()
    val voiceFeedbackAvailable by vm.voiceFeedbackAvailable.collectAsState()
    val autoStartUiState by vm.autoStartUiState.collectAsState()
    val infoSlots by vm.infoSlots.collectAsState()
    val shouldFinish by vm.shouldFinish.collectAsState()
    val showCommentDialog by vm.showCommentDialog.collectAsState()
    val showStopConfirmation by vm.showStopConfirmation.collectAsState()
    val showIntervalSetDialog by vm.showIntervalSetDialog.collectAsState()
    val workoutType by vm.currentWorkoutType.collectAsState()

    val instance = remember { Instance.getInstance(context) }

    val onBack: () -> Unit = {
        if (recordingState == RecordingState.IDLE)
            vm.finish()
        else
            vm.requestStopConfirmation()
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(shouldFinish) {
        if (shouldFinish) {
            onFinish() // Assumed to be the back navigation route operation thing.
        }
    }

    if (showStopConfirmation) {
        StopConfirmDialog(
            onConfirm = { vm.dismissStopConfirmation(); vm.stop(StopReason.BACK_BUTTON_PRESSED) },
            onDismiss = { vm.dismissStopConfirmation() }
        )
    }

    if (showIntervalSetDialog) {
        SelectIntervalSetDialog(
            onSelect = { vm.onIntervalSetSelected(it) },
            onDismiss = { vm.dismissIntervalSetDialog() },
            onManage = { vm.dismissIntervalSetDialog(); onManageIntervalSets() },
        )
    }

    val running = recordingState != RecordingState.IDLE
    var mapExpanded by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    val pc = de.tadris.fitness.ui.theme.PassadaTheme.colors

    Box(Modifier.fillMaxSize().background(pc.bg)) {
    Column(modifier = Modifier.fillMaxSize()) {
        val mapModifier = if (running && !mapExpanded) {
            Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(14.dp).fillMaxWidth().height(250.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
        } else Modifier.weight(1f)
        Box(modifier = mapModifier) {
            mainContent()

            RecordingTopOverlay(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (running && !mapExpanded) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))
                    .padding(10.dp),
                recordingState = recordingState,
                gpsState = gpsState,
                canStart = canStart,
                hrConnectionState = hrConnectionState,
                onBack = if (running && mapExpanded) ({ mapExpanded = false }) else onBack,
                onChooseBluetooth = { vm.requestChooseBluetoothDevice() },
            )

            mapOverlays()

            AutoStartOverlay(
                autoStartState = autoStartUiState,
                distanceUnitUtils = instance.distanceUnitUtils,
                onAbort = { EventBus.getDefault().post(AutoStartCancelEvent) }
            )
        }

        if (!running) {
            Surface(shape = RectangleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                workoutType?.let { wt ->
                    PreStartBottomSheet(
                        workoutType = wt,
                        canStart = canStart,
                        voiceFeedbackAvailable = voiceFeedbackAvailable,
                        useAutoPause = instance.userPreferences.useAutoPause,
                        onStart = { vm.start(StartReason.START_BUTTON) },
                        onAutoStartCustomDelay = onAutoStartCustomDelay,
                        onAutoStartWaitForGps = onAutoStartWaitForGps,
                        onAutoStartOnMove = onAutoStartOnMove,
                        onBluetooth = { vm.requestChooseBluetoothDevice() },
                        onIntervalSet = { vm.requestIntervalSetDialog() },
                        onSettings = onOpenSettings,
                    )
                }
            }
        } else if (!mapExpanded) {
            Box(Modifier.weight(1f)) {
                RecordingActiveBottomSheet(
                    activeDuration = values.activeDuration,
                    infoSlots = infoSlots,
                    recordingState = recordingState,
                    distanceUnitUtils = instance.distanceUnitUtils,
                    onPauseResume = { vm.toggleManualPause() },
                    onStop = { vm.stop(StopReason.STOP_BUTTON_PRESSED) },
                    onSlotClick = { slot, isLongClick ->
                        if (isLongClick) vm.requestSelectInfoDialog(slot)
                    },
                    workoutTypeTitle = workoutType?.title ?: "",
                    onLock = { locked = true },
                    onToggleMap = { mapExpanded = true },
                )
            }
        } else {
            Surface(shape = RectangleShape, color = pc.solid) {
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    de.tadris.fitness.ui.components.MetricNumber(
                        instance.distanceUnitUtils.getHourMinuteSecondTime(values.activeDuration).removePrefix("0:"),
                        style = de.tadris.fitness.ui.theme.PassadaType.numberXL,
                    )
                    de.tadris.fitness.ui.dashboard.SquareIconButton(
                        androidx.compose.ui.res.painterResource(de.tadris.fitness.R.drawable.ph_caret_down_r), null, { mapExpanded = false }, size = 48.dp,
                    )
                }
            }
        }
    }

    // Bloqueio de tela: absorve toques; segure para desbloquear
    if (locked) {
        Box(
            Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.35f))
                .pointerInput(Unit) { detectTapGestures(onLongPress = { locked = false }) },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(pc.s1).padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(de.tadris.fitness.R.drawable.ph_lock), null, tint = pc.ink)
                Text(androidx.compose.ui.res.stringResource(de.tadris.fitness.R.string.screen_locked).uppercase(), style = de.tadris.fitness.ui.theme.PassadaType.title2, color = pc.ink)
                Text(androidx.compose.ui.res.stringResource(de.tadris.fitness.R.string.hold_to_unlock), style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
        }
    }

    // Concluir e salvar (substitui o diálogo de comentário)
    if (showCommentDialog) {
        SaveWorkoutScreen(
            onSave = { vm.onCommentEntered(it) },
            onDiscard = { vm.discardLastWorkout() },
        )
    }
    }
}
