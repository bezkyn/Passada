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

import de.tadris.fitness.ui.theme.glassScrollEdges
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.dashboard.DashboardViewModel
import de.tadris.fitness.ui.dashboard.PassadaBottomBar
import de.tadris.fitness.ui.dashboard.PassadaTab
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.dashboard.SquareIconButton
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.Icon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Histórico (proposta, página 32): busca, filtros por tipo, tendência do ritmo e lista por mês. */
@Composable
fun HistoryScreen(
    onWorkoutClick: (Workout) -> Unit,
    onTab: (PassadaTab) -> Unit,
    onNewActivity: () -> Unit,
) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val vm: DashboardViewModel = viewModel()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val units = Instance.getInstance(context).distanceUnitUtils

    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    val types = remember(workouts) { workouts.map { it.workoutTypeId }.distinct().take(6) }
    val shown = workouts.filter { w ->
        (filter == null || w.workoutTypeId == filter) &&
            (query.isBlank() || workoutTitle(context, w).contains(query, ignoreCase = true))
    }
    val monthFmt = remember { SimpleDateFormat("MMMM 'de' yyyy", Locale.getDefault()) }
    val grouped = shown.groupBy { monthFmt.format(Date(it.start)).replaceFirstChar { c -> c.uppercase() } }

    // ritmo médio por semana (min/km), só atividades com distância
    val weekly = remember(shown) {
        shown.filter { it.distance > 0 }.groupBy { startOfWeek(it.start) }.toSortedMap()
            .map { (_, ws) -> ws.sumOf { it.activeDuration / 60000.0 } / (ws.sumOf { it.distance } / 1000.0) }
            .takeLast(8)
    }

    Scaffold(
        containerColor = pc.bg,
        topBar = {
            PassadaTopBar(stringResource(R.string.nav_history), actions = {
                SquareIconButton(painterResource(R.drawable.ph_search), stringResource(R.string.search), { searching = !searching; if (!searching) query = "" })
            })
        },
        bottomBar = { PassadaBottomBar(PassadaTab.HISTORY, onTab, onNewActivity) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.glassScrollEdges(padding),
            contentPadding = PaddingValues(top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 16.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (searching) item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search)) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChipP(stringResource(R.string.filter_all), filter == null) { filter = null } }
                    items(types) { id ->
                        val t = de.tadris.fitness.data.WorkoutTypeManager.getInstance().getWorkoutTypeById(context, id)
                        FilterChipP(t.title, filter == id) { filter = id }
                    }
                }
            }
            if (weekly.isNotEmpty()) item {
                PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text(stringResource(R.string.avg_pace).uppercase(), style = PassadaType.title2, color = pc.ink)
                            Text(stringResource(R.string.pace_trend_sub, weekly.size), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                        }
                        MetricNumber(units.getPace(weekly.last()), style = PassadaType.numberM.copy(fontSize = PassadaType.numberM.fontSize * 1.1f), color = pc.limeText)
                    }
                    Spacer(Modifier.height(8.dp))
                    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                        drawLine(pc.line, Offset(0f, size.height - 1), Offset(size.width, size.height - 1))
                        val mn = weekly.min(); val mx = weekly.max(); val span = (mx - mn).takeIf { it > 0 } ?: 1.0
                        val pts = weekly.mapIndexed { i, v ->
                            val x = if (weekly.size == 1) size.width - 6.dp.toPx() else i * (size.width - 12.dp.toPx()) / (weekly.size - 1) + 6.dp.toPx()
                            val y = (size.height * 0.15f + (v - mn) / span * size.height * 0.6f).toFloat()
                            Offset(x, y)
                        }
                        val line = if (pts.size == 1) listOf(Offset(size.width * 0.9f, pts[0].y), pts[0]) else pts
                        for (i in 1 until line.size) drawLine(pc.limeText, line[i - 1], line[i], strokeWidth = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                        drawCircle(pc.limeText, 5.dp.toPx(), pts.last())
                    }
                }
            }
            grouped.forEach { (month, list) ->
                item { PassadaLabel(month, Modifier.padding(start = 4.dp, top = 4.dp)) }
                item {
                    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                        list.forEachIndexed { i, w ->
                            val type = w.getWorkoutType(context)
                            Row(
                                Modifier.fillMaxWidth().clickable { onWorkoutClick(w) }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconTile(painterResource(Icon.getIcon(type.icon)), Color(type.color), size = 36.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(workoutTitle(context, w), style = MaterialTheme.typography.titleSmall, color = pc.ink, maxLines = 1)
                                    Text(friendlyWhen(context, w.start), style = MaterialTheme.typography.bodySmall, color = pc.muted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MetricNumber(if (w.distance > 0) units.getDistance(w.distance.toInt()) else shortDuration(w.activeDuration), style = PassadaType.numberM)
                                    Text(units.getHourMinuteSecondTime(w.activeDuration).removePrefix("0:"), style = MaterialTheme.typography.labelSmall, color = pc.muted)
                                }
                            }
                            if (i < list.lastIndex) HorizontalDivider(Modifier.padding(start = 62.dp), color = pc.line)
                        }
                    }
                }
            }
            item {
                Text(stringResource(R.string.history_end), style = MaterialTheme.typography.bodySmall, color = pc.faint,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
fun FilterChipP(text: String, selected: Boolean, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) pc.solid else pc.muted,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) pc.ink else pc.s1)
            .border(1.dp, pc.line, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
