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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.max

/** Pontos (lat, lon) de uma atividade, carregados do banco fora da thread principal. */
@Composable
fun rememberRoutePoints(workoutId: Long): List<Pair<Double, Double>> {
    val context = LocalContext.current
    val points by produceState(initialValue = emptyList<Pair<Double, Double>>(), workoutId) {
        value = withContext(Dispatchers.IO) {
            val samples = Instance.getInstance(context).db.workoutDao().getAllSamplesOfWorkout(workoutId)
            val step = max(1, samples.size / 400) // no máximo ~400 pontos
            samples.filterIndexed { i, _ -> i % step == 0 || i == samples.lastIndex }.map { it.latitude to it.longitude }
        }
    }
    return points
}

/**
 * Miniatura da rota no estilo da proposta: fundo de mapa neutro com ruas sugeridas,
 * rota em coral, largada em lima e chegada na cor do texto.
 * Se a atividade não tiver GPS, não desenha nada.
 */
@Composable
fun RouteThumbnail(
    workoutId: Long,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp,
    cornerRadius: Dp = 14.dp,
    live: Boolean = false,
) {
    val points = rememberRoutePoints(workoutId)
    if (points.size < 2) return
    RouteCanvas(points, modifier.fillMaxWidth().height(height).clip(androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius)), live)
}

@Composable
fun RouteCanvas(points: List<Pair<Double, Double>>, modifier: Modifier, live: Boolean = false) {
    val pc = PassadaTheme.colors
    Box(modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(pc.map)
            // ruas sugeridas (decorativas, como no desenho da proposta)
            val w = size.width; val h = size.height
            val road = pc.road
            drawLine(road, Offset(0f, h * 0.73f), Offset(w, h * 0.27f), strokeWidth = 9.dp.toPx())
            drawLine(road, Offset(w * 0.19f, 0f), Offset(w * 0.37f, h), strokeWidth = 5.dp.toPx())
            drawLine(road, Offset(w * 0.69f, 0f), Offset(w * 0.78f, h), strokeWidth = 5.dp.toPx())
            drawLine(road, Offset(0f, h * 0.22f), Offset(w, h * 0.53f), strokeWidth = 3.dp.toPx())
            drawLine(road, Offset(w * 0.46f, 0f), Offset(w * 0.49f, h), strokeWidth = 2.5.dp.toPx())

            if (points.size < 2) return@Canvas
            val lat0 = points.minOf { it.first }; val lat1 = points.maxOf { it.first }
            val lon0 = points.minOf { it.second }; val lon1 = points.maxOf { it.second }
            val k = cos(Math.toRadians((lat0 + lat1) / 2))
            val spanX = max((lon1 - lon0) * k, 1e-6)
            val spanY = max(lat1 - lat0, 1e-6)
            val pad = 16.dp.toPx()
            val scale = minOf((w - 2 * pad) / spanX, (h - 2 * pad) / spanY)
            val ox = (w - spanX * scale) / 2
            val oy = (h - spanY * scale) / 2
            fun pt(p: Pair<Double, Double>) = Offset(
                (ox + (p.second - lon0) * k * scale).toFloat(),
                (oy + (lat1 - p.first) * scale).toFloat(),
            )
            val path = Path()
            points.forEachIndexed { i, p -> val o = pt(p); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            drawPath(path, Brand.Coral, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            val start = pt(points.first()); val end = pt(points.last())
            drawCircle(pc.map, 7.dp.toPx(), start); drawCircle(Brand.Lime, 5.dp.toPx(), start)
            if (live) {
                drawCircle(Brand.Coral.copy(alpha = 0.25f), 14.dp.toPx(), end)
                drawCircle(androidx.compose.ui.graphics.Color.White, 8.dp.toPx(), end)
                drawCircle(Brand.Coral, 6.dp.toPx(), end)
            } else {
                drawCircle(pc.map, 7.dp.toPx(), end); drawCircle(pc.ink, 5.dp.toPx(), end)
            }
        }
    }
}
