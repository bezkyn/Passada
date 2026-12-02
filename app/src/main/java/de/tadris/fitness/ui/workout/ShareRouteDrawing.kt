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
package de.tadris.fitness.ui.workout

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.ui.theme.Brand
import kotlin.math.cos
import kotlin.math.max

/** Ponto do percurso já projetado num plano (x para a direita, y para baixo), sem escala. */
private data class PlanePoint(val x: Double, val y: Double)

/**
 * Só o desenho do percurso, sem mapa: linha coral com contorno branco e sombra, para ficar
 * legível sobre qualquer foto. O traço ocupa a área central com uma margem de [marginFraction].
 */
@Composable
fun RouteDrawing(
    samples: List<RouteSample>,
    modifier: Modifier = Modifier,
    lineColor: Color = Brand.Coral,
    outlineColor: Color = Color.White,
    marginFraction: Float = 0.18f,
) {
    val points = remember(samples) { project(samples) }
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val w = size.width * (1 - 2 * marginFraction)
        val h = size.height * (1 - 2 * marginFraction)
        val spanX = max(maxX - minX, 1e-9)
        val spanY = max(maxY - minY, 1e-9)
        val scale = minOf(w / spanX, h / spanY)
        val offX = (size.width - spanX * scale) / 2
        val offY = (size.height - spanY * scale) / 2
        fun map(p: PlanePoint) = Offset(((p.x - minX) * scale + offX).toFloat(), ((p.y - minY) * scale + offY).toFloat())

        val path = Path()
        points.forEachIndexed { i, p ->
            val o = map(p)
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        val base = 5.dp.toPx()
        // sombra, contorno branco e a linha
        drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(width = base * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, outlineColor, style = Stroke(width = base * 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, lineColor, style = Stroke(width = base, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val start = map(points.first())
        val end = map(points.last())
        drawCircle(Color.White, radius = base * 1.6f, center = end)
        drawCircle(Brand.Ink, radius = base * 1.0f, center = end)
        drawCircle(Color.White, radius = base * 1.6f, center = start)
        drawCircle(Brand.Lime, radius = base * 1.0f, center = start)
    }
}

/** Projeção equiretangular simples: suficiente para percursos de alguns quilômetros. */
private fun project(samples: List<RouteSample>): List<PlanePoint> {
    if (samples.isEmpty()) return emptyList()
    val meanLat = samples.sumOf { it.latitude } / samples.size
    val k = cos(Math.toRadians(meanLat))
    // menos pontos deixa o desenho leve sem mudar a forma
    val step = max(1, samples.size / 1500)
    val picked = samples.filterIndexed { i, _ -> i % step == 0 || i == samples.lastIndex }
    return picked.map { PlanePoint(it.longitude * k, -it.latitude) }
}
