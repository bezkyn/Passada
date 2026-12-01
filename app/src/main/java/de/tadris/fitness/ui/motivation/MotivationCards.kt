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

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.motivation.AchievementMetric
import de.tadris.fitness.motivation.AchievementState
import de.tadris.fitness.motivation.Motivation
import de.tadris.fitness.motivation.RecordEvent
import de.tadris.fitness.motivation.RecordKind
import de.tadris.fitness.motivation.StreakInfo
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.passada.DAY_MS
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import java.util.Date
import java.util.Locale

// ---------------- Formatação ----------------

/** "28:41" ou "1:02:10". */
fun formatEffortTime(ms: Long): String {
    val totalSecs = ms / 1000
    val h = totalSecs / 3600
    val m = (totalSecs / 60) % 60
    val s = totalSecs % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) else String.format(Locale.ROOT, "%d:%02d", m, s)
}

fun formatRecordValue(context: Context, kind: RecordKind, value: Double): String {
    val units = Instance.getInstance(context).distanceUnitUtils
    return when (kind) {
        RecordKind.LONGEST -> units.getDistance(value.toInt())
        RecordKind.ASCENT -> units.getElevation(value.toInt())
        else -> formatEffortTime(value.toLong())
    }
}

@Composable
fun recordLabel(kind: RecordKind): String = when (kind) {
    RecordKind.BEST_1K -> stringResource(R.string.record_1k)
    RecordKind.BEST_5K -> stringResource(R.string.record_5k)
    RecordKind.BEST_10K -> stringResource(R.string.record_10k)
    RecordKind.BEST_HALF -> stringResource(R.string.record_half)
    RecordKind.LONGEST -> stringResource(R.string.record_longest)
    RecordKind.ASCENT -> stringResource(R.string.record_ascent)
}

/** Diferença entre o recorde novo e o anterior: "19 s mais rápido", "+1,2 km". */
fun recordImprovement(context: Context, e: RecordEvent): String? {
    val prev = e.previous ?: return null
    val units = Instance.getInstance(context).distanceUnitUtils
    return when (e.kind) {
        RecordKind.LONGEST -> context.getString(R.string.record_more_distance, units.getDistance((e.value - prev).toInt()))
        RecordKind.ASCENT -> context.getString(R.string.record_more_ascent, units.getElevation((e.value - prev).toInt()))
        else -> {
            val diff = ((prev - e.value) / 1000).toLong()
            if (diff >= 60) context.getString(R.string.record_faster, formatEffortTime(diff * 1000))
            else context.getString(R.string.record_faster_seconds, diff.coerceAtLeast(1))
        }
    }
}

fun shortDate(context: Context, t: Long): String =
    Instance.getInstance(context).userDateTimeUtils.format(Date(t), "d MMM")

fun typeTitle(context: Context, typeId: String): String =
    runCatching { WorkoutTypeManager.getInstance().getWorkoutTypeById(context, typeId).title }.getOrDefault(typeId)

@Composable
fun achievementTitle(id: String): String = stringResource(
    when (id) {
        "first" -> R.string.ach_first
        "workouts_10" -> R.string.ach_workouts_10
        "workouts_50" -> R.string.ach_workouts_50
        "workouts_100" -> R.string.ach_workouts_100
        "km_100" -> R.string.ach_km_100
        "km_500" -> R.string.ach_km_500
        "km_1000" -> R.string.ach_km_1000
        "streak_4" -> R.string.ach_streak_4
        "streak_12" -> R.string.ach_streak_12
        "streak_26" -> R.string.ach_streak_26
        "single_10k" -> R.string.ach_single_10k
        "half_marathon" -> R.string.ach_half_marathon
        "ascent_500" -> R.string.ach_ascent_500
        "run_5k_30" -> R.string.ach_run_5k_30
        "early_bird" -> R.string.ach_early_bird
        else -> R.string.ach_challenge
    }
)

@Composable
fun achievementDescription(state: AchievementState): String {
    val t = state.def.target
    val km = if (t % 1.0 == 0.0) t.toInt().toString() else String.format(Locale.getDefault(), "%.1f", t)
    return when (state.def.metric) {
        AchievementMetric.WORKOUTS -> pluralStringResource(R.plurals.ach_desc_workouts, t.toInt(), t.toInt())
        AchievementMetric.TOTAL_KM -> stringResource(R.string.ach_desc_total, km)
        AchievementMetric.STREAK_WEEKS -> stringResource(R.string.ach_desc_streak, t.toInt())
        AchievementMetric.SINGLE_KM -> stringResource(R.string.ach_desc_single, km)
        AchievementMetric.SINGLE_ASCENT -> stringResource(R.string.ach_desc_ascent, t.toInt())
        AchievementMetric.RUN_5K_MINUTES -> stringResource(R.string.ach_desc_run5k, t.toInt())
        AchievementMetric.EARLY_START -> stringResource(R.string.ach_desc_early)
        AchievementMetric.CHALLENGE -> stringResource(R.string.ach_desc_challenge)
    }
}

fun achievementIcon(metric: AchievementMetric): Int = when (metric) {
    AchievementMetric.WORKOUTS -> R.drawable.ph_sneaker_move_fill
    AchievementMetric.TOTAL_KM -> R.drawable.ph_trophy_fill
    AchievementMetric.STREAK_WEEKS -> R.drawable.ph_fire_fill
    AchievementMetric.SINGLE_KM -> R.drawable.ph_path_fill
    AchievementMetric.SINGLE_ASCENT -> R.drawable.ph_mountains_fill
    AchievementMetric.RUN_5K_MINUTES -> R.drawable.ph_timer_fill
    AchievementMetric.EARLY_START -> R.drawable.ph_calendar_check_fill
    AchievementMetric.CHALLENGE -> R.drawable.ph_flag_checkered_fill
}

@Composable
fun achievementColor(metric: AchievementMetric): Color {
    val pc = PassadaTheme.colors
    return when (metric) {
        AchievementMetric.WORKOUTS -> pc.coral
        AchievementMetric.TOTAL_KM -> pc.coral
        AchievementMetric.STREAK_WEEKS -> pc.lime
        AchievementMetric.SINGLE_KM -> pc.time
        AchievementMetric.SINGLE_ASCENT -> pc.altitude
        AchievementMetric.RUN_5K_MINUTES -> pc.speed
        AchievementMetric.EARLY_START -> pc.energy
        AchievementMetric.CHALLENGE -> pc.lime
    }
}

// ---------------- Peças ----------------

/** Barra de progresso inclinada; [extra] desenha um trecho a mais em lima (o que esta atividade somou). */
@Composable
fun SkewProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = PassadaTheme.colors.coral,
    extra: Float = 0f,
    height: Dp = 10.dp,
) {
    val f = fraction.coerceIn(0f, 1f)
    val e = extra.coerceIn(0f, 1f - f)
    Row(modifier.fillMaxWidth().height(height).clip(SkewShape(16f, 3.dp)).background(PassadaTheme.colors.s2)) {
        if (f > 0f) Box(Modifier.fillMaxHeight().weight(f).background(color))
        if (e > 0f) Box(Modifier.fillMaxHeight().weight(e).background(PassadaTheme.colors.lime))
        val rest = 1f - f - e
        if (rest > 0f) Box(Modifier.fillMaxHeight().weight(rest))
    }
}

/** Sequência de semanas: chama, número, texto e as últimas 8 semanas como barras inclinadas. */
@Composable
fun StreakCard(streak: StreakInfo, modifier: Modifier = Modifier) {
    val pc = PassadaTheme.colors
    PassadaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(painterResource(R.drawable.ph_fire_fill), pc.limeText, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    pluralStringResource(R.plurals.streak_weeks, streak.current, streak.current).uppercase(),
                    style = PassadaType.title2, color = pc.ink,
                )
                val text = when {
                    streak.current == 0 -> stringResource(R.string.streak_start)
                    streak.thisWeekActive -> stringResource(R.string.streak_kept, streak.best)
                    else -> stringResource(R.string.streak_at_risk)
                }
                Text(text, style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            streak.recentWeeks.forEachIndexed { i, active ->
                val current = i == streak.recentWeeks.lastIndex
                Box(
                    Modifier.weight(1f).height(24.dp).clip(SkewShape(12f, 3.dp))
                        .background(if (active) pc.lime else if (current) pc.line else pc.s2)
                )
            }
        }
    }
}

/** Recordes pessoais do tipo mais usado: três cartões lado a lado. */
@Composable
fun RecordsRow(typeId: String, records: List<RecordEvent>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val shown = pickHomeRecords(records)
    val now = System.currentTimeMillis()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shown.forEach { r ->
            PassadaCard(Modifier.weight(1f), contentPadding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(recordLabel(r.kind), style = MaterialTheme.typography.bodySmall, color = pc.muted, maxLines = 1, modifier = Modifier.weight(1f))
                }
                androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                Text(formatRecordValue(context, r.kind, r.value), style = PassadaType.numberL, color = pc.ink, maxLines = 1)
                androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                if (now - r.date < 7 * DAY_MS && r.previous != null) {
                    PassadaTag(stringResource(R.string.record_new_tag))
                } else {
                    Text(shortDate(context, r.date), style = MaterialTheme.typography.labelSmall, color = pc.muted, maxLines = 1)
                }
            }
        }
    }
}

/** Até três recordes: tempos em distâncias fixas primeiro, depois a mais longa e a maior subida. */
fun pickHomeRecords(records: List<RecordEvent>): List<RecordEvent> {
    val order = listOf(RecordKind.BEST_5K, RecordKind.BEST_1K, RecordKind.LONGEST, RecordKind.BEST_10K, RecordKind.BEST_HALF, RecordKind.ASCENT)
    return order.mapNotNull { k -> records.firstOrNull { it.kind == k } }.take(3)
}

/** Desafio do mês com barra lima. */
@Composable
fun ChallengeCard(monthDistance: Double, challenge: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val units = Instance.getInstance(context).distanceUnitUtils
    val monthName = Instance.getInstance(context).userDateTimeUtils.format(Date(), "MMMM")
    val done = monthDistance >= challenge
    PassadaCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PassadaLabel(stringResource(R.string.challenge_of_month, monthName), Modifier.weight(1f))
            if (done) PassadaTag(stringResource(R.string.challenge_done))
            else Text(
                pluralStringResource(R.plurals.days_left, Motivation.daysLeftInMonth(), Motivation.daysLeftInMonth()),
                style = MaterialTheme.typography.labelSmall, color = pc.muted,
            )
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(units.getDistanceWithoutUnit(monthDistance.toInt(), true, 1), style = PassadaType.numberL.copy(fontSize = PassadaType.numberL.fontSize * 1.15f), color = pc.ink)
            Text(" / " + units.getDistance(challenge).uppercase(), style = PassadaType.numberM.copy(fontSize = PassadaType.numberM.fontSize * 0.8f), color = pc.muted, modifier = Modifier.padding(bottom = 2.dp))
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
        SkewProgress((monthDistance / challenge).toFloat(), color = pc.lime, height = 8.dp)
        if (!done) {
            val left = challenge - monthDistance
            val perDay = left / Motivation.daysLeftInMonth()
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.challenge_per_day, units.getDistance(perDay.toInt())),
                style = MaterialTheme.typography.bodySmall, color = pc.muted,
            )
        }
    }
}

/** Diálogo para escolher uma distância (meta da semana ou desafio do mês). */
@Composable
fun DistanceGoalDialog(title: String, currentMeters: Int, presetsKm: List<Int>, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val pc = PassadaTheme.colors
    var text by remember { mutableStateOf(if (currentMeters > 0) (currentMeters / 1000).toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetsKm.forEach { km ->
                        val selected = text == km.toString()
                        Box(
                            Modifier.clip(SkewShape(12f, 3.dp))
                                .background(if (selected) pc.coral else pc.s2)
                                .clickable { text = km.toString() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("$km", style = PassadaType.tag, color = if (selected) Color.White else pc.ink)
                        }
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> text = v.filter { it.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.goal_km_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(stringResource(R.string.goal_zero_hint), style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm((text.toIntOrNull() ?: 0) * 1000) }) { Text(stringResource(R.string.okay)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
