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

package de.tadris.fitness.ui.passada

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewBar
import de.tadris.fitness.ui.dashboard.DashboardViewModel
import de.tadris.fitness.ui.dashboard.PassadaBottomBar
import de.tadris.fitness.ui.dashboard.PassadaTab
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.dashboard.SquareIconButton
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class Period { WEEK, MONTH, YEAR, ALL }

/** Estatísticas (proposta, página 31): Semana/Mês/Ano/Tudo, total em número grande, barras e 3 totais. */
@Composable
fun PassadaStatsScreen(onTab: (PassadaTab) -> Unit, onNewActivity: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val units = Instance.getInstance(context).distanceUnitUtils
    val vm: DashboardViewModel = viewModel()
    val all by vm.workouts.collectAsStateWithLifecycle()

    var period by rememberSaveable { mutableStateOf(Period.MONTH) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var typeFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var filterMenu by rememberSaveable { mutableStateOf(false) }

    val workouts = all.filter { typeFilter == null || it.workoutTypeId == typeFilter }
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance()

    // intervalo do período escolhido e suas subdivisões (barras)
    val (from, to, label) = when (period) {
        Period.WEEK -> {
            val s = startOfWeek(now) + offset * 7 * DAY_MS
            Triple(s, s + 7 * DAY_MS, SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(s)) + " – " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(s + 6 * DAY_MS)))
        }
        Period.MONTH -> {
            cal.timeInMillis = startOfDay(now); cal.set(Calendar.DAY_OF_MONTH, 1); cal.add(Calendar.MONTH, offset)
            val s = cal.timeInMillis; cal.add(Calendar.MONTH, 1)
            Triple(s, cal.timeInMillis, SimpleDateFormat("MMMM 'de' yyyy", Locale.getDefault()).format(Date(s)).replaceFirstChar { it.uppercase() })
        }
        Period.YEAR -> {
            cal.timeInMillis = startOfDay(now); cal.set(Calendar.DAY_OF_YEAR, 1); cal.add(Calendar.YEAR, offset)
            val s = cal.timeInMillis; cal.add(Calendar.YEAR, 1)
            Triple(s, cal.timeInMillis, SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(s)))
        }
        Period.ALL -> Triple(0L, Long.MAX_VALUE, stringResource(R.string.period_all_time))
    }
    val inRange = workouts.filter { it.start in from until to }

    val buckets: List<Pair<String, List<de.tadris.fitness.data.Workout>>> = when (period) {
        Period.WEEK -> {
            val days = stringResource(R.string.week_days_short).split(',')
            (0 until 7).map { i -> days.getOrElse(i) { "" } to inRange.filter { it.start in (from + i * DAY_MS) until (from + (i + 1) * DAY_MS) } }
        }
        Period.MONTH -> {
            val weeks = generateSequence(startOfWeek(from)) { it + 7 * DAY_MS }.takeWhile { it < to }.toList()
            weeks.map { w ->
                val c = Calendar.getInstance().apply { timeInMillis = w + 3 * DAY_MS }
                "S${c.get(Calendar.WEEK_OF_YEAR)}" to inRange.filter { it.start in w until w + 7 * DAY_MS }
            }
        }
        Period.YEAR -> {
            val fmt = SimpleDateFormat("MMM", Locale.getDefault())
            (0 until 12).map { m ->
                val c = Calendar.getInstance().apply { timeInMillis = from; add(Calendar.MONTH, m) }
                val s = c.timeInMillis; c.add(Calendar.MONTH, 1)
                fmt.format(Date(s)).take(3) to inRange.filter { it.start in s until c.timeInMillis }
            }
        }
        Period.ALL -> {
            inRange.groupBy { Calendar.getInstance().apply { timeInMillis = it.start }.get(Calendar.YEAR) }
                .toSortedMap().map { (y, ws) -> y.toString() to ws }.takeLast(8)
        }
    }
    val useDistance = inRange.sumOf { it.distance } > 0
    val values = buckets.map { (_, ws) -> if (useDistance) ws.sumOf { it.distance } else ws.sumOf { it.activeDuration }.toDouble() }
    val maxV = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val best = values.indices.maxByOrNull { values[it] }?.takeIf { values[it] > 0 }
    val activeBuckets = values.count { it > 0 }

    Scaffold(
        containerColor = pc.bg,
        topBar = {
            PassadaTopBar(stringResource(R.string.statistics), actions = {
                Box {
                    SquareIconButton(painterResource(R.drawable.ph_funnel), stringResource(R.string.filter_type), { filterMenu = true })
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.filter_all)) }, onClick = { typeFilter = null; filterMenu = false })
                        all.map { it.workoutTypeId }.distinct().forEach { id ->
                            val t = WorkoutTypeManager.getInstance().getWorkoutTypeById(context, id)
                            DropdownMenuItem(text = { Text(t.title) }, onClick = { typeFilter = id; filterMenu = false })
                        }
                    }
                }
            })
        },
        bottomBar = { PassadaBottomBar(PassadaTab.STATS, onTab, onNewActivity) },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // controle segmentado
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(14.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(Period.WEEK to R.string.period_week, Period.MONTH to R.string.period_month, Period.YEAR to R.string.period_year, Period.ALL to R.string.period_all).forEach { (p, res) ->
                    val on = p == period
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp)).background(if (on) pc.coral else Color.Transparent).clickable { period = p; offset = 0 },
                        contentAlignment = Alignment.Center,
                    ) { Text(stringResource(res), style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else pc.muted) }
                }
            }
            if (period != Period.ALL) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    SquareIconButton(painterResource(R.drawable.ph_caret_left), null, { offset -= 1 }, size = 36.dp)
                    Text(label, style = MaterialTheme.typography.titleSmall, color = pc.ink)
                    SquareIconButton(painterResource(R.drawable.ph_caret_right), null, { if (offset < 0) offset += 1 }, size = 36.dp)
                }
            }
            PassadaCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PassadaLabel(stringResource(if (useDistance) R.string.workoutDistance else R.string.workoutDuration))
                        MetricNumber(
                            if (useDistance) units.getDistance(inRange.sumOf { it.distance }.toInt()) else shortDuration(inRange.sumOf { it.activeDuration }),
                            style = PassadaType.numberXL.copy(fontSize = PassadaType.numberXL.fontSize * 0.76f),
                        )
                    }
                    if (activeBuckets > 0) PassadaTag(stringResource(R.string.active_buckets, activeBuckets), icon = painterResource(R.drawable.ph_trend_up))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().height(116.dp), verticalAlignment = Alignment.Bottom) {
                    buckets.forEachIndexed { i, (lab, _) ->
                        val v = values[i]
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (i == best) MetricNumber(if (useDistance) units.getDistance(v.toInt()).substringBeforeLast(' ') else shortDuration(v.toLong()), style = PassadaType.numberM.copy(fontSize = PassadaType.numberM.fontSize * 0.7f))
                            SkewBar(
                                width = if (buckets.size > 8) 14.dp else 28.dp,
                                height = if (v > 0) (6 + 74 * (v / maxV)).dp else 5.dp,
                                color = if (v > 0) pc.coral else pc.s2,
                            )
                            Text(lab, style = MaterialTheme.typography.labelSmall, color = if (v > 0) pc.ink else pc.faint, fontWeight = if (v > 0) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(R.drawable.ph_timer, pc.time, shortDuration(inRange.sumOf { it.activeDuration }), stringResource(R.string.workoutDuration).lowercase(), Modifier.weight(1f))
                MiniStat(R.drawable.ph_flag_duo, pc.coralText, inRange.size.toString(), stringResource(R.string.workouts).lowercase(), Modifier.weight(1f))
                MiniStat(R.drawable.ph_fire, pc.energy, inRange.sumOf { it.kcal }.toInt().toString(), "kcal", Modifier.weight(1f))
            }
            if (inRange.any { it.distance > 0 }) {
                val d = inRange.filter { it.distance > 0 }
                val pace = d.sumOf { it.activeDuration / 60000.0 } / (d.sumOf { it.distance } / 1000.0)
                val speed = d.sumOf { it.distance } / (d.sumOf { it.activeDuration } / 1000.0)
                PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(painterResource(R.drawable.ph_lightning), pc.pace, size = 38.dp)
                        Column {
                            Text(stringResource(R.string.avg_pace) + " " + units.getPace(pace), style = MaterialTheme.typography.titleSmall, color = pc.ink)
                            Text(units.getSpeed(speed), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(icon: Int, tint: Color, value: String, label: String, modifier: Modifier) {
    PassadaCard(modifier, contentPadding = 12.dp) {
        IconTile(painterResource(icon), tint, size = 32.dp)
        Spacer(Modifier.height(8.dp))
        MetricNumber(value, style = PassadaType.numberM.copy(fontSize = PassadaType.numberM.fontSize * 1.1f))
        Text(label, style = MaterialTheme.typography.labelSmall, color = PassadaTheme.colors.muted)
    }
}
