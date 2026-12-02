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

package de.tadris.fitness.ui.workout.show

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.ui.components.MetricNumber
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewBar
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.util.unit.DistanceUnitUtils
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Um trecho de 1 km: ritmo (min/km) e variação de altitude (m). */
data class Split(val index: Int, val paceMinPerKm: Double, val elevationDelta: Double, val partial: Boolean)

private fun haversine(a: RouteSample, b: RouteSample): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(h), sqrt(1 - h))
}

/** Parciais a cada [stepMeters], pelo tempo relativo (já desconta pausas). */
fun computeSplits(
    samples: List<RouteSample>,
    stepMeters: Double = 1000.0,
    pauses: List<de.tadris.fitness.data.WorkoutPause> = emptyList(),
): List<Split> {
    if (samples.size < 2) return emptyList()
    val manual = pauses.filter { it.userInitiated }
    val out = mutableListOf<Split>()
    var dist = 0.0
    var startTime = samples.first().relativeTime
    var startElev = samples.first().elevationMSL
    var nextMark = stepMeters
    for (i in 1 until samples.size) {
        // A reta percorrida durante uma pausa manual não entra nas parciais (auditoria CALC-01)
        if (manual.none { it.startDate >= samples[i - 1].timestamp && it.endDate <= samples[i].timestamp }) {
            dist += haversine(samples[i - 1], samples[i])
        }
        if (dist >= nextMark) {
            val minutes = (samples[i].relativeTime - startTime) / 60000.0
            out += Split(out.size + 1, minutes / (stepMeters / 1000.0), samples[i].elevationMSL - startElev, false)
            startTime = samples[i].relativeTime; startElev = samples[i].elevationMSL; nextMark += stepMeters
        }
    }
    val rest = dist - (nextMark - stepMeters)
    if (rest > stepMeters * 0.2) {
        val minutes = (samples.last().relativeTime - startTime) / 60000.0
        out += Split(out.size + 1, minutes / (rest / 1000.0), samples.last().elevationMSL - startElev, true)
    }
    return out
}

private fun minSec(minutes: Double): String {
    val total = (minutes * 60).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

/** Tags do topo: melhor km (lima) e subida acumulada. */
@Composable
fun DetailTags(splits: List<Split>, ascentText: String?) {
    val best = splits.filter { !it.partial }.minByOrNull { it.paceMinPerKm }
    if (best == null && ascentText == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (best != null) PassadaTag(stringResource(R.string.best_split, minSec(best.paceMinPerKm)))
        if (ascentText != null) PassadaTag("+$ascentText", container = PassadaTheme.colors.s2, content = PassadaTheme.colors.ink)
    }
}

@Composable
private fun CardHeader(title: String, right: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(title.uppercase(), style = PassadaType.title2, color = PassadaTheme.colors.ink)
        Text(right, style = MaterialTheme.typography.bodySmall, color = PassadaTheme.colors.muted)
    }
}

/** Altitude (proposta, página 30): linha com área, mínimo–máximo e tags de subida e descida. */
@Composable
fun AltitudeCard(samples: List<RouteSample>, units: DistanceUnitUtils, minE: Double, maxE: Double, ascent: Double, descent: Double, durationMs: Long) {
    val pc = PassadaTheme.colors
    val pts = remember(samples) { val step = max(1, samples.size / 200); samples.filterIndexed { i, _ -> i % step == 0 }.map { it.relativeTime to it.elevationMSL } }
    if (pts.size < 2) return
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        CardHeader(stringResource(R.string.height), "${units.getElevation(minE.toInt())} – ${units.getElevation(maxE.toInt())}")
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(84.dp)) {
            val t0 = pts.first().first; val t1 = max(pts.last().first, t0 + 1)
            val lo = minE - 2; val span = max(maxE - lo, 1.0)
            fun o(p: Pair<Long, Double>) = Offset(((p.first - t0).toFloat() / (t1 - t0)) * size.width, (size.height - ((p.second - lo) / span * size.height * 0.92)).toFloat())
            val line = Path(); pts.forEachIndexed { i, p -> val q = o(p); if (i == 0) line.moveTo(q.x, q.y) else line.lineTo(q.x, q.y) }
            val area = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(area, pc.altitude.copy(alpha = 0.16f))
            drawPath(line, pc.altitude, style = Stroke(width = 2.5.dp.toPx()))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val min = (durationMs / 60000).toInt()
            listOf("0 min", "${min / 2}", "$min").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = pc.faint) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PassadaTag(stringResource(R.string.ascent_tag, units.getElevation(ascent.toInt())), icon = painterResource(R.drawable.ph_arrow_up_right))
            PassadaTag(stringResource(R.string.descent_tag, units.getElevation(descent.toInt())), container = pc.s2, content = pc.ink, icon = painterResource(R.drawable.ph_arrow_down_right))
        }
    }
}

/** Velocidade (proposta, página 30): tempo em cada faixa de velocidade; a faixa mais frequente fica cheia. */
@Composable
fun SpeedHistogramCard(samples: List<RouteSample>, units: DistanceUnitUtils, topSpeed: Double) {
    val pc = PassadaTheme.colors
    val bins = remember(samples) {
        val speeds = samples.zipWithNext().filter { it.second.relativeTime > it.first.relativeTime }.map { (a, b) -> b.speed to (b.relativeTime - a.relativeTime) }
            .filter { it.first > 0.3 }
        if (speeds.isEmpty()) return@remember null
        val lo = speeds.minOf { it.first }; val hi = speeds.maxOf { it.first }
        val n = 14; val w = max((hi - lo) / n, 0.01)
        val arr = DoubleArray(n)
        speeds.forEach { (s, dt) -> arr[((s - lo) / w).toInt().coerceIn(0, n - 1)] += dt.toDouble() }
        Triple(arr, lo, hi)
    } ?: return
    val (arr, lo, hi) = bins
    val maxV = arr.max().takeIf { it > 0 } ?: 1.0
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        CardHeader(stringResource(R.string.workoutSpeed), stringResource(R.string.max_speed, units.getSpeed(topSpeed)))
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(70.dp)) {
            val bw = size.width / arr.size
            arr.forEachIndexed { i, v ->
                val h = max(2.dp.toPx(), (v / maxV * (size.height - 4)).toFloat())
                drawRoundRect(
                    color = if (v / maxV >= 0.3) Brand.Coral else Brand.Coral.copy(alpha = 0.22f),
                    topLeft = Offset(i * bw + 1.5f, size.height - h), size = Size(bw - 3f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(units.getSpeed(lo), style = MaterialTheme.typography.labelSmall, color = pc.faint)
            Text(stringResource(R.string.time_per_band), style = MaterialTheme.typography.labelSmall, color = pc.faint)
            Text(units.getSpeed(hi), style = MaterialTheme.typography.labelSmall, color = pc.faint)
        }
    }
}

/** Parciais (proposta, página 30): barras inclinadas; o km mais rápido em coral cheio. */
@Composable
fun SplitsCard(splits: List<Split>, units: DistanceUnitUtils) {
    if (splits.isEmpty()) return
    val pc = PassadaTheme.colors
    val bestPace = splits.filter { !it.partial }.minOfOrNull { it.paceMinPerKm } ?: splits.minOf { it.paceMinPerKm }
    val worst = splits.maxOf { it.paceMinPerKm }
    PassadaCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        CardHeader(stringResource(R.string.splits_title), stringResource(R.string.every_km))
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            splits.forEach { s ->
                val best = s.paceMinPerKm == bestPace && !s.partial
                val frac = (0.55 + 0.45 * (worst - s.paceMinPerKm) / max(worst - bestPace, 0.01)).toFloat().coerceIn(0.3f, 1f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (s.partial) "${s.index}*" else "${s.index}", style = MaterialTheme.typography.bodySmall, color = pc.muted, modifier = Modifier.width(20.dp))
                    MetricNumber(minSec(s.paceMinPerKm), style = PassadaType.numberM.copy(fontSize = PassadaType.numberM.fontSize * 0.9f), color = if (best) pc.coralText else pc.ink, modifier = Modifier.width(54.dp))
                    Box(Modifier.weight(1f)) {
                        SkewBar(width = 1.dp, height = 10.dp, color = if (best) Brand.Coral else Brand.Coral.copy(alpha = 0.28f), modifier = Modifier.fillMaxWidth(frac).height(10.dp))
                    }
                    val e = s.elevationDelta.toInt()
                    Text((if (e >= 0) "+" else "−") + units.getElevation(kotlin.math.abs(e)), style = MaterialTheme.typography.labelSmall, color = pc.muted, modifier = Modifier.width(46.dp))
                }
            }
        }
    }
}
