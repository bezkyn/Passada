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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.ui.components.BarChartData
import de.tadris.fitness.ui.components.IconTile
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewBar
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import java.text.NumberFormat

/**
 * Pedômetro do dia no estilo Passada: passos em número grande, meta com barra
 * inclinada (lima quando batida), distância e minutos ativos, e os últimos 7 dias.
 */
@Composable
internal fun PassadaStepsCard(
    todaySteps: Int,
    stepGoal: Int,
    todayActiveMinutes: Int,
    todayDistanceMeters: Int,
    weekly: BarChartData,
    onClick: () -> Unit,
    onGoalClick: () -> Unit,
) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val nf = NumberFormat.getIntegerInstance()
    val progress = if (stepGoal > 0) (todaySteps.toFloat() / stepGoal).coerceIn(0f, 1f) else 0f
    val reached = stepGoal in 1..todaySteps
    val maxWeek = weekly.entries.maxOrNull()?.takeIf { it > 0 } ?: 1

    PassadaCard(Modifier.fillMaxWidth(), onClick = onClick, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconTile(painterResource(R.drawable.ph_steps_duo), pc.limeText, size = 36.dp)
            PassadaLabel(stringResource(R.string.steps_today), Modifier.weight(1f))
            if (reached) PassadaTag(stringResource(R.string.goal_reached), icon = painterResource(R.drawable.ph_check_fat))
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(nf.format(todaySteps), style = PassadaType.numberXL, color = pc.ink)
            Text(
                "/ " + nf.format(stepGoal),
                style = MaterialTheme.typography.bodyMedium, color = pc.muted,
                modifier = Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(6.dp)).clickable(onClick = onGoalClick).padding(2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        // barra de meta inclinada
        Box(Modifier.fillMaxWidth().height(12.dp).clip(SkewShape(14f, 2.dp)).background(pc.s2)) {
            Box(Modifier.fillMaxWidth(progress).height(12.dp).clip(SkewShape(14f, 2.dp)).background(if (reached) Brand.Lime else Brand.Coral))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(Instance.getInstance(context).distanceUnitUtils.getDistance(todayDistanceMeters), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            Text(stringResource(R.string.active_minutes_short, todayActiveMinutes), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
        }
        if (weekly.entries.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                weekly.entries.forEachIndexed { i, v ->
                    val last = i == weekly.entries.lastIndex
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SkewBar(
                            width = 18.dp,
                            height = if (v > 0) (5 + 33f * v / maxWeek).dp else 5.dp,
                            color = when {
                                v <= 0 -> pc.s2
                                stepGoal in 1..v -> Brand.Lime
                                else -> if (last) Brand.Coral else Brand.Coral.copy(alpha = 0.45f)
                            },
                        )
                        Text(
                            weekly.labels.getOrElse(i) { "" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (last) FontWeight.Bold else FontWeight.Medium,
                            color = if (last) pc.ink else pc.faint,
                        )
                    }
                }
            }
        }
    }
}

/** Convite para ligar o pedômetro (aparece no Início até ser ativado ou dispensado). */
@Composable
internal fun PassadaStepsPrompt(onEnable: () -> Unit, onDismiss: () -> Unit) {
    val pc = PassadaTheme.colors
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(painterResource(R.drawable.ph_steps_duo), pc.limeText, size = 42.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.steps_prompt_title).uppercase(), style = PassadaType.title2, color = pc.ink)
                Text(stringResource(R.string.steps_prompt_text), style = MaterialTheme.typography.bodySmall, color = pc.muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.not_now), style = MaterialTheme.typography.labelLarge, color = pc.muted,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onDismiss).padding(horizontal = 10.dp, vertical = 10.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.enable).uppercase(), style = PassadaType.tag, color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.clip(SkewShape(10f, 8.dp)).background(Brand.Coral).clickable(onClick = onEnable).padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}
