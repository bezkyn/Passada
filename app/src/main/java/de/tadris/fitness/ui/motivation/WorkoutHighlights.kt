/*
 * Copyright (c) 2026 Passada
 *
 * This file is part of Passada, based on FitoTrack.
 *
 * Passada is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Passada is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.motivation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.motivation.AchievementState
import de.tadris.fitness.motivation.Motivation
import de.tadris.fitness.motivation.MotivationSnapshot
import de.tadris.fitness.motivation.MotivationViewModel
import de.tadris.fitness.motivation.RecordEvent
import de.tadris.fitness.motivation.RouteComparison
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.passada.startOfWeek
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType

/**
 * O que a atividade conquistou: recorde novo, comparação no mesmo percurso, conquistas
 * liberadas e quanto somou na meta da semana. Tudo calculado no aparelho.
 */
@Composable
fun WorkoutHighlights(workoutId: Long, modifier: Modifier = Modifier) {
    val vm: MotivationViewModel = viewModel()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val snap = snapshot ?: return
    if (snap.workouts.none { it.id == workoutId }) return
    val records = Motivation.recordsSetBy(snap, workoutId)
    val route = Motivation.compareRoute(snap, workoutId)
    val unlocked = Motivation.achievementsUnlockedBy(snap, workoutId)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (records.isNotEmpty()) NewRecordCard(records)
        if (route != null) RouteCard(route, workoutId)
        unlocked.forEach { UnlockedCard(it) }
        WeekContribution(snap, workoutId)
    }
}

@Composable
private fun NewRecordCard(records: List<RecordEvent>) {
    val context = LocalContext.current
    val main = records.first()
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Coral)
            .diagonalAccentOnCoral()
    ) {
        Column(Modifier.padding(18.dp).fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PassadaTag(stringResource(R.string.record_new), container = Brand.Ink, content = Brand.Lime)
            Text(stringResource(R.string.record_best_of, recordLabel(main.kind)).uppercase(), style = PassadaType.title2, color = Color.White)
            Text(formatRecordValue(context, main.kind, main.value), style = PassadaType.numberXL, color = Color.White, maxLines = 1)
            recordImprovement(context, main)?.let { imp ->
                val prev = main.previous?.let { formatRecordValue(context, main.kind, it) } ?: ""
                Text(stringResource(R.string.record_vs_previous, imp, prev), style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            records.drop(1).forEach { r ->
                Text(
                    "+ " + recordLabel(r.kind) + ": " + formatRecordValue(context, r.kind, r.value),
                    style = MaterialTheme.typography.bodyMedium, color = Color.White,
                )
            }
        }
    }
}

/** Faixas lima e branca à direita, sobre o fundo coral. */
private fun Modifier.diagonalAccentOnCoral(): Modifier = this.drawBehind {
    val dx = size.height * kotlin.math.tan(Math.toRadians(16.0)).toFloat()
    fun band(right: Float, width: Float, color: Color) {
        val path = Path().apply {
            moveTo(right - width + dx, 0f)
            lineTo(right + dx, 0f)
            lineTo(right, size.height)
            lineTo(right - width, size.height)
            close()
        }
        drawPath(path, color)
    }
    band(size.width - 14.dp.toPx(), 22.dp.toPx(), Brand.Lime)
    band(size.width - 46.dp.toPx(), 10.dp.toPx(), Color.White.copy(alpha = 0.35f))
}

@Composable
private fun RouteCard(route: RouteComparison, workoutId: Long) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val fastest = route.ranking.first().activeDuration.coerceAtLeast(1)
    val shown = route.ranking.take(4).let { top ->
        if (top.none { it.id == workoutId }) top.take(3) + route.ranking.first { it.id == workoutId } else top
    }
    PassadaCard(Modifier.fillMaxWidth()) {
        PassadaLabel(stringResource(R.string.route_you_vs_you))
        Spacer(Modifier.size(2.dp))
        Text(
            stringResource(R.string.route_same_times, route.total, route.position),
            style = MaterialTheme.typography.titleSmall, color = pc.ink,
        )
        Spacer(Modifier.size(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { w ->
                val mine = w.id == workoutId
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        formatEffortTime(w.activeDuration), style = PassadaType.numberM,
                        color = if (mine) pc.ink else pc.muted, modifier = Modifier.width(64.dp), maxLines = 1,
                    )
                    val f = (fastest.toFloat() / w.activeDuration.coerceAtLeast(1)).coerceIn(0.15f, 1f)
                    Row(Modifier.weight(1f)) {
                        Box(
                            Modifier.weight(f).height(10.dp).clip(SkewShape(16f, 3.dp))
                                .background(if (mine) pc.coral else pc.line)
                        )
                        if (f < 1f) Spacer(Modifier.weight(1f - f))
                    }
                    Text(
                        if (mine) stringResource(R.string.today) else shortDate(context, w.start),
                        style = MaterialTheme.typography.labelSmall, color = if (mine) pc.ink else pc.muted,
                        modifier = Modifier.width(48.dp), maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockedCard(state: AchievementState) {
    val pc = PassadaTheme.colors
    val color = achievementColor(state.def.metric)
    PassadaCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(56.dp).clip(SkewShape(8f, 16.dp)).background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(achievementIcon(state.def.metric)), null, tint = color, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PassadaLabel(stringResource(R.string.achievement_unlocked), color = pc.limeText)
                Text(achievementTitle(state.def.id).uppercase(), style = PassadaType.title2, color = pc.ink)
                Text(achievementDescription(state), style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
        }
    }
}

@Composable
private fun WeekContribution(snap: MotivationSnapshot, workoutId: Long) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val goal = snap.weeklyGoal
    val workout = snap.workouts.firstOrNull { it.id == workoutId } ?: return
    if (goal <= 0 || workout.distance <= 0 || workout.start < startOfWeek(System.currentTimeMillis())) return
    val units = Instance.getInstance(context).distanceUnitUtils
    val before = (snap.weekDistance - workout.distance).coerceAtLeast(0.0)
    PassadaCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PassadaLabel(stringResource(R.string.weekly_goal), Modifier.weight(1f))
            Text("+" + units.getDistance(workout.distance.toInt()).uppercase(), style = PassadaType.numberM, color = pc.ink)
        }
        Spacer(Modifier.size(10.dp))
        SkewProgress((before / goal).toFloat(), extra = (workout.distance / goal).toFloat())
        Spacer(Modifier.size(8.dp))
        val left = goal - snap.weekDistance
        Text(
            if (left <= 0) stringResource(R.string.weekly_goal_done)
            else stringResource(
                R.string.weekly_goal_progress,
                units.getDistance(snap.weekDistance.toInt()), units.getDistance(goal), units.getDistance(left.toInt()),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = if (left <= 0) pc.limeText else pc.muted,
        )
    }
}
