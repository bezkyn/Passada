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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.SkewBar
import de.tadris.fitness.ui.components.diagonalAccent
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.Icon
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * Cartão principal do Início: resumo dos últimos 7 dias com a faixa diagonal da marca,
 * número grande de distância, tempo e quantidade, barras por dia e os esportes mais feitos.
 */
@Composable
internal fun ThisWeekCard(
    weeklyWorkouts: List<Workout>,
    rangeStartMillis: Long,
) {
    val context = LocalContext.current
    val instance = Instance.getInstance(context)

    val totalDistance = weeklyWorkouts.sumOf { it.distance }.toInt()
    val totalDuration = weeklyWorkouts.sumOf { it.activeDuration }
    val workoutCount = weeklyWorkouts.size
    val useDistance = totalDistance > 0

    val mainValue = if (useDistance) instance.distanceUnitUtils.getDistance(totalDistance)
    else instance.distanceUnitUtils.getHourMinuteTime(totalDuration)
    val timeText = instance.distanceUnitUtils.getHourMinuteTime(totalDuration)
    val kcal = weeklyWorkouts.sumOf { it.kcal }.toInt()

    // Um valor por dia (distância, ou tempo se não houver distância)
    val days = remember(weeklyWorkouts, rangeStartMillis) {
        val start = Calendar.getInstance().apply {
            timeInMillis = rangeStartMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        (0 until 7).map { i ->
            val from = start + i * DAY_MS
            val inDay = weeklyWorkouts.filter { it.start in from until from + DAY_MS }
            val v = if (useDistance) inDay.sumOf { it.distance } else inDay.sumOf { it.activeDuration }.toDouble()
            fmt.format(Date(from)).uppercase() to v
        }
    }
    val maxDay = days.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1.0

    val byType = remember(weeklyWorkouts) {
        weeklyWorkouts.groupBy { it.workoutTypeId }.entries.sortedByDescending { it.value.size }.take(3)
    }

    PassadaCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Box(modifier = Modifier.fillMaxWidth().diagonalAccent()) {
            Column(modifier = Modifier.padding(18.dp).fillMaxWidth(0.72f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PassadaLabel(stringResource(R.string.homeLast7DaysWorkouts))
                MetricNumber(value = mainValue, style = PassadaType.numberXL)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (useDistance) Text(timeText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (kcal > 0) Text("$kcal kcal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$workoutCount ${stringResource(R.string.workouts).lowercase()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Bottom) {
                    days.forEachIndexed { i, (label, v) ->
                        val active = v > 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SkewBar(
                                width = 16.dp,
                                height = if (active) (6 + 38 * (v / maxDay)).dp else 5.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (i == 6) FontWeight.Bold else FontWeight.Normal,
                                color = if (active || i == 6) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        }
        if (byType.size > 1) {
            val resources = LocalResources.current
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                byType.forEach { (_, workouts) ->
                    val type = workouts.first().getWorkoutType(context)
                    val dist = workouts.sumOf { it.distance }.toInt()
                    val reps = workouts.sumOf { it.repetitions }
                    val metric = if (dist == 0 && reps > 0) {
                        "$reps ${resources.getQuantityString(type.repeatingExerciseNameOrDefault, reps)}"
                    } else instance.distanceUnitUtils.getDistance(dist)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconTile(painterResource(Icon.getIcon(type.icon)), Color(type.color), size = 26.dp)
                        Text(metric, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
