/*
 * Copyright (c) 2026 Stride
 *
 * This file is part of Stride.
 *
 * Stride is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Stride is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.workout.show

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.HeartRateSample
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.onboarding.maxHeartRate
import de.tadris.fitness.ui.passada.shortDuration
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType

/** Limites das 5 zonas, em fração da FC máxima: Z1 50–60%, Z2 60–70%, Z3 70–80%, Z4 80–90%, Z5 90%+. */
private val ZONE_LOWER = listOf(0.5, 0.6, 0.7, 0.8, 0.9)

/** Tempo (ms) passado em cada zona, somando o intervalo entre amostras seguidas (pausas ficam de fora). */
fun timeInZones(samples: List<HeartRateSample>, maxHr: Int): List<Long> {
    val out = LongArray(5)
    for (i in 1 until samples.size) {
        val dt = samples[i].relativeTime - samples[i - 1].relativeTime
        if (dt <= 0 || dt > 30_000) continue // buraco grande: provável perda do sensor
        val f = samples[i - 1].heartRate.toDouble() / maxHr
        val z = ZONE_LOWER.indexOfLast { f >= it }
        if (z >= 0) out[z] += dt
    }
    return out.toList()
}

/** Cartão "Zonas de frequência cardíaca" no detalhe da atividade (só com sensor de FC). */
@Composable
fun HeartRateZonesCard(samples: List<HeartRateSample>) {
    if (samples.size < 10) return
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val prefs = remember { Instance.getInstance(context).userPreferences }
    val maxHr = remember { prefs.age?.let { maxHeartRate(it) } ?: 190 }
    val zones = remember(samples, maxHr) { timeInZones(samples, maxHr) }
    val total = zones.sum().coerceAtLeast(1)
    val colors = listOf(Color(0xFF7CC4FF), Color(0xFF4FD1C5), pc.lime, Color(0xFFFFB547), pc.coral)
    val names = listOf(R.string.hr_z1, R.string.hr_z2, R.string.hr_z3, R.string.hr_z4, R.string.hr_z5)
    PassadaCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.hr_zones).uppercase(), style = PassadaType.title2, color = pc.ink, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.hr_max_value, maxHr), style = MaterialTheme.typography.labelMedium, color = pc.muted)
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (z in 4 downTo 0) {
                val f = zones[z].toFloat() / total
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Z${z + 1}", style = PassadaType.numberM, color = colors[z], modifier = Modifier.width(30.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(names[z]), style = MaterialTheme.typography.labelSmall, color = pc.muted)
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(SkewShape(16f, 3.dp)).background(pc.s2)) {
                            if (f > 0f) Box(Modifier.fillMaxWidth(f).height(10.dp).clip(SkewShape(16f, 3.dp)).background(colors[z]))
                        }
                    }
                    Text(shortDuration(zones[z]), style = MaterialTheme.typography.labelMedium, color = pc.ink, modifier = Modifier.width(64.dp))
                }
            }
        }
        if (prefs.age == null) {
            Spacer(Modifier.height(10.dp))
            PassadaLabel(stringResource(R.string.hr_zones_no_age))
        }
    }
}
