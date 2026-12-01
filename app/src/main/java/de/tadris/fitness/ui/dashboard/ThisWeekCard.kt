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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.SkewBar
import de.tadris.fitness.ui.components.diagonalAccent
import de.tadris.fitness.ui.motivation.SkewProgress
import de.tadris.fitness.ui.passada.DAY_MS
import de.tadris.fitness.ui.passada.shortDuration
import de.tadris.fitness.ui.passada.startOfDay
import de.tadris.fitness.ui.passada.startOfWeek
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType

/**
 * Cartão "Esta semana" (proposta, página 23): faixa diagonal coral e lima, distância
 * em número XL, tempo · kcal · atividades e as barras de segunda a domingo.
 */
@Composable
internal fun ThisWeekCard(allWorkouts: List<Workout>, weeklyGoal: Int = 0, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val units = Instance.getInstance(context).distanceUnitUtils
    val now = System.currentTimeMillis()
    val weekStart = remember(now / DAY_MS) { startOfWeek(now) }
    val week = remember(allWorkouts, weekStart) { allWorkouts.filter { it.start >= weekStart && it.start < weekStart + 7 * DAY_MS } }
    val todayIndex = ((startOfDay(now) - weekStart) / DAY_MS).toInt().coerceIn(0, 6)

    val distance = week.sumOf { it.distance }.toInt()
    val duration = week.sumOf { it.activeDuration }
    val kcal = week.sumOf { it.kcal }.toInt()
    val perDay = (0 until 7).map { i ->
        val from = weekStart + i * DAY_MS
        val inDay = week.filter { it.start in from until from + DAY_MS }
        if (distance > 0) inDay.sumOf { it.distance } else inDay.sumOf { it.activeDuration }.toDouble()
    }
    val maxDay = perDay.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val dayLabels = stringResource(R.string.week_days_short).split(',')
    val pc = PassadaTheme.colors

    PassadaCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp, onClick = onClick) {
        Box(modifier = Modifier.fillMaxWidth().diagonalAccent(stripeWidth = 112.dp, limeWidth = 12.dp, gap = 22.dp)) {
            Column(
                modifier = Modifier.padding(18.dp).widthIn(max = 230.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val hasGoal = weeklyGoal > 0
                PassadaLabel(stringResource(if (hasGoal) R.string.weekly_goal else R.string.this_week))
                Row(verticalAlignment = Alignment.Bottom) {
                    MetricNumber(
                        value = if (hasGoal) units.getDistanceWithoutUnit(distance, true, 1)
                        else if (distance > 0 || week.isEmpty()) units.getDistance(distance) else shortDuration(duration),
                        style = PassadaType.numberXL,
                    )
                    if (hasGoal) {
                        Text(
                            " / " + units.getDistance(weeklyGoal).uppercase(),
                            style = PassadaType.numberM,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                if (hasGoal) {
                    SkewProgress(distance.toFloat() / weeklyGoal)
                    Text(
                        if (distance >= weeklyGoal) stringResource(R.string.weekly_goal_done)
                        else stringResource(R.string.weekly_goal_left, units.getDistance(weeklyGoal - distance)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (distance >= weeklyGoal) PassadaTheme.colors.limeText else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val st = MaterialTheme.typography.bodyMedium
                    val c = MaterialTheme.colorScheme.onSurfaceVariant
                    Text(shortDuration(duration), style = st, color = c)
                    Text("$kcal kcal", style = st, color = c)
                    Text(pluralStringResource(R.plurals.activities_count, week.size, week.size), style = st, color = c)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Bottom) {
                    perDay.forEachIndexed { i, v ->
                        val active = v > 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            SkewBar(
                                width = 16.dp,
                                height = if (active) (8 + 36 * (v / maxDay)).dp else 5.dp,
                                color = if (active) pc.coral else pc.s2,
                            )
                            Text(
                                dayLabels.getOrElse(i) { "" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active || i == todayIndex) FontWeight.Bold else FontWeight.Medium,
                                color = if (active || i == todayIndex) pc.ink else pc.faint,
                            )
                        }
                    }
                }
            }
        }
    }
}
