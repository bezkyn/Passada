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

package de.tadris.fitness.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.LabeledMetric
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.theme.FitoTrackTheme
import de.tadris.fitness.util.Icon
import java.util.Date

/** Cartão de atividade: tipo, nome e data; três números (distância, tempo, ritmo). */
@Composable
internal fun WorkoutListItem(
    workout: Workout,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val instance = Instance.getInstance(context)
    val workoutType = workout.getWorkoutType(context)
    val units = instance.distanceUnitUtils

    val dateText = de.tadris.fitness.ui.passada.friendlyWhen(context, workout.start)
    val durationText = units.getHourMinuteSecondTime(workout.activeDuration).removePrefix("0:")
    val hasDistance = workout.distance > 0.0
    val hasReps = !hasDistance && workout.repetitions > 0
    val repsText = if (hasReps) {
        "${workout.repetitions} ${LocalResources.current.getQuantityString(workoutType.getRepeatingExerciseNameOrDefault(), workout.repetitions)}"
    } else ""
    val title = de.tadris.fitness.ui.passada.workoutTitle(context, workout)

    PassadaCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(
                painter = painterResource(Icon.getIcon(workoutType.icon)),
                tint = Color(workoutType.color),
                size = 40.dp,
                contentDescription = workoutType.title,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
            )
        }
        if (hasDistance) {
            Spacer(Modifier.height(12.dp))
            de.tadris.fitness.ui.passada.RouteThumbnail(workoutId = workout.id, height = 112.dp)
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                hasDistance -> {
                    LabeledMetric(stringResource(R.string.workoutDistance), units.getDistance(workout.distance.toInt()), Modifier.weight(1f), de.tadris.fitness.ui.theme.PassadaType.numberM.copy(fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp)))
                    LabeledMetric(stringResource(R.string.time), durationText, Modifier.weight(1f), de.tadris.fitness.ui.theme.PassadaType.numberM.copy(fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp)))
                    LabeledMetric(stringResource(R.string.pace_short), units.getPace(workout.averagePaceActive), Modifier.weight(1f), de.tadris.fitness.ui.theme.PassadaType.numberM.copy(fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp)))
                }
                hasReps -> {
                    LabeledMetric(workoutType.title, repsText, Modifier.weight(1f))
                    LabeledMetric(stringResource(R.string.workoutDuration), durationText, Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
                else -> {
                    LabeledMetric(stringResource(R.string.workoutDuration), durationText, Modifier.weight(1f))
                    if (workout.kcal > 0) LabeledMetric("kcal", "${workout.kcal.toInt()}", Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
@Preview
private fun WorkoutListItemPreview() {
    val workout = Workout(
        id = 0,
        uuid = "",
        start = System.currentTimeMillis() - 3_600_000,
        end = System.currentTimeMillis(),
        activeDuration = 3_600_000,
        comment = "Morning run",
        distance = 10_000.0,
        repetitions = 0,
        energy = 1_500_000.0,
        workoutTypeId = "running",
        intervalSetUsedId = -1,
    )
    FitoTrackTheme {
        WorkoutListItem(workout, onClick = {}, onLongClick = {})
    }
}
