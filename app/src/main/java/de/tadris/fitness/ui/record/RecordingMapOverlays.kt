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

import de.tadris.fitness.ui.theme.PhIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.recording.GpsState
import de.tadris.fitness.recording.RecordingState
import de.tadris.fitness.recording.component.HeartRateComponent

@Composable
fun RecordingTopOverlay(
    recordingState: RecordingState,
    gpsState: GpsState,
    canStart: Boolean,
    hrConnectionState: HeartRateComponent.HeartRateConnectionState,
    onBack: () -> Unit,
    onChooseBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Back pill button — CenterStart
        MapPillButton(
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = onBack,
        ) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(
                    if (recordingState == RecordingState.IDLE) R.drawable.ph_caret_left else R.drawable.ph_caret_down_r
                ),
                contentDescription = null,
            )
        }

        // Status pill — Center
        StatusPill(
            recordingState = recordingState,
            gpsState = gpsState,
            canStart = canStart,
            modifier = Modifier.align(Alignment.Center),
        )

        // HR pill button — CenterEnd
        MapPillButton(
            modifier = Modifier.align(Alignment.CenterEnd),
            onClick = onChooseBluetooth,
        ) {
            HrStatusIcon(hrConnectionState)
        }
    }
}

@Composable
fun StatusPill(
    recordingState: RecordingState,
    gpsState: GpsState,
    canStart: Boolean,
    modifier: Modifier = Modifier,
) {
    val (dotColor, label) = when {
        recordingState == RecordingState.RUNNING ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.limeText to stringResource(R.string.recording_status_recording)
        recordingState == RecordingState.AUTO_PAUSE ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.energy to stringResource(R.string.recording_status_paused_auto)
        recordingState == RecordingState.MANUAL_PAUSE ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.energy to stringResource(R.string.recording_status_paused_manual)

        recordingState == RecordingState.STOPPED ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.coralText to stringResource(R.string.recording_status_stopped)
        canStart ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.limeText to stringResource(R.string.recording_status_ready)
        gpsState == GpsState.SIGNAL_BAD ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.energy to stringResource(R.string.recording_status_gps_weak)
        else ->
            de.tadris.fitness.ui.theme.PassadaTheme.colors.energy to stringResource(R.string.recording_status_gps_searching)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = de.tadris.fitness.ui.theme.PassadaTheme.colors.sheet,
        border = androidx.compose.foundation.BorderStroke(1.dp, de.tadris.fitness.ui.theme.PassadaTheme.colors.line),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
        ) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ph_crosshair),
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = dotColor,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
fun GpsInfoPill(
    gpsState: GpsState,
    satelliteCount: Int,
    modifier: Modifier = Modifier,
) {
    val (iconRes, tintColor, label) = when (gpsState) {
        GpsState.SIGNAL_GOOD ->
            Triple(
                R.drawable.ic_gps_fixed,
                de.tadris.fitness.ui.theme.PassadaTheme.colors.limeText,
                stringResource(R.string.recording_gps_accurate)
            )
        GpsState.SIGNAL_BAD ->
            Triple(
                R.drawable.ic_gps_fixed,
                de.tadris.fitness.ui.theme.PassadaTheme.colors.energy,
                stringResource(R.string.recording_gps_weak, satelliteCount)
            )
        else ->
            Triple(
                R.drawable.ic_gps_no_fix,
                de.tadris.fitness.ui.theme.PassadaTheme.colors.faint,
                stringResource(R.string.recording_gps_searching, satelliteCount)
            )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = de.tadris.fitness.ui.theme.PassadaTheme.colors.sheet,
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
fun MapControlButtons(
    mapController: RecordingMapController,
    isMapMoved: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(
            visible = isMapMoved,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            MapPillButton(
                onClick = { mapController.focusGps() },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gps_fixed),
                    contentDescription = null,
                )
            }
        }
        MapPillButton(onClick = { mapController.zoomIn() }) {
            Icon(
                painter = painterResource(R.drawable.ic_map_zoomin),
                contentDescription = stringResource(R.string.zoom_in),
            )
        }
        MapPillButton(onClick = { mapController.zoomOut() }) {
            Icon(
                painter = painterResource(R.drawable.ic_map_zoomout),
                contentDescription = stringResource(R.string.zoom_out),
            )
        }
    }
}

@Composable
private fun MapPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = de.tadris.fitness.ui.theme.PassadaTheme.colors.sheet,
        border = androidx.compose.foundation.BorderStroke(1.dp, de.tadris.fitness.ui.theme.PassadaTheme.colors.line),
        modifier = modifier.size(44.dp),
    ) {
        IconButton(onClick = onClick) {
            content()
        }
    }
}
