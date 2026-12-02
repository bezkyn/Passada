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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaType
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

/** Os fundos desenhados (sem imagem): a ordem é a da barra de escolha. */
enum class ShareDesign { PULSO, PISTA, TOPOGRAFIA, VELOCIDADE, TRES_PASSADAS, CORAL, GRADE, AMANHECER }

private val Line = Color(0xFF2C323C)
private val S2 = Color(0xFF232831)
private val Steel = Brand.Steel
private val Dusk = Color(0xFF2A1618)

/** Fundo coral pede o percurso em branco com contorno escuro; os demais, coral com contorno branco. */
val ShareDesign.isLight get() = this == ShareDesign.CORAL

/**
 * Desenha o fundo escolhido. As medidas vêm de um quadro de 270 × 480 (a proposta) e são
 * esticadas para o tamanho real, então o mesmo desenho serve para a prévia pequena e a imagem final.
 */
@Composable
fun ShareDesignBackground(design: ShareDesign, modifier: Modifier = Modifier) {
    when (design) {
        ShareDesign.CORAL -> CoralBackground(modifier)
        else -> Canvas(modifier.clipToBounds()) {
            when (design) {
                ShareDesign.PULSO -> pulso()
                ShareDesign.PISTA -> pista()
                ShareDesign.TOPOGRAFIA -> topografia()
                ShareDesign.VELOCIDADE -> velocidade()
                ShareDesign.TRES_PASSADAS -> tresPassadas()
                ShareDesign.GRADE -> grade()
                ShareDesign.AMANHECER -> amanhecer()
                ShareDesign.CORAL -> Unit
            }
        }
    }
}

private val DrawScope.sx get() = size.width / 270f
private val DrawScope.sy get() = size.height / 480f

/** Faixa inclinada a 16°, como a assinatura da marca. */
private fun DrawScope.band(x: Float, w: Float, color: Color, alpha: Float = 1f) {
    val dx = size.height * tan(Math.toRadians(16.0)).toFloat()
    val p = Path().apply {
        moveTo(x + dx, 0f); lineTo(x + dx + w, 0f); lineTo(x + w, size.height); lineTo(x, size.height); close()
    }
    drawPath(p, color, alpha = alpha)
}

private fun DrawScope.pulso() {
    drawRect(Brand.Ink)
    band(170 * sx, 140 * sx, Brand.Coral)
    band(140 * sx, 14 * sx, Brand.Lime)
}

private fun DrawScope.pista() {
    drawRect(Brand.Ink)
    val c = Offset(size.width / 2, size.height / 2)
    val s = minOf(sx, sy)
    rotate(-16f, c) {
        for (i in 0 until 9) {
            val rx = (60 + i * 22) * s
            val ry = (150 + i * 22) * s
            val coral = i == 5
            drawRoundRect(
                color = if (coral) Brand.Coral else if (i % 2 == 1) S2 else Line,
                topLeft = Offset(c.x - rx, c.y - ry),
                size = Size(2 * rx, 2 * ry),
                cornerRadius = CornerRadius(rx, rx),
                style = Stroke(width = (if (coral) 5f else 2f) * s),
            )
        }
    }
}

private fun DrawScope.topografia() {
    drawRect(Brand.Ink)
    val cx = 150 * sx
    val cy = 250 * sy
    val s = minOf(sx, sy)
    for (k in 0 until 14) {
        val r0 = (18 + k * 20) * s
        val p = Path()
        var a = 0
        while (a <= 360) {
            val t = Math.toRadians(a.toDouble())
            val r = r0 * (1 + 0.18 * sin(3 * t + k * 0.4) + 0.08 * cos(5 * t))
            val x = (cx + r * cos(t) * 1.1).toFloat()
            val y = (cy + r * sin(t) * 1.45).toFloat()
            if (a == 0) p.moveTo(x, y) else p.lineTo(x, y)
            a += 8
        }
        val coral = k == 7
        drawPath(p, if (coral) Brand.Coral else Line, style = Stroke(width = (if (coral) 2f else 1.2f) * s))
    }
}

private fun DrawScope.velocidade() {
    drawRect(Brand.Ink)
    val brush = Brush.horizontalGradient(
        0f to Brand.Coral.copy(alpha = 0f), 0.6f to Brand.Coral, 1f to Brand.Lime,
        startX = 0f, endX = size.width,
    )
    val rnd = Random(7)
    val k = tan(Math.toRadians(16.0)).toFloat()
    repeat(34) {
        val y = rnd.nextFloat() * size.height
        val x = (-40 + rnd.nextFloat() * (270 + 100)) * sx
        val len = (40 + rnd.nextFloat() * 130) * sx
        val h = listOf(2f, 2f, 3f, 5f)[rnd.nextInt(4)] * sx
        val alpha = 0.25f + rnd.nextFloat() * 0.65f
        // inclinado: x recua conforme desce (skewX -16°)
        val p = Path().apply {
            moveTo(x - y * k, y); lineTo(x + len - y * k, y)
            lineTo(x + len - (y + h) * k, y + h); lineTo(x - (y + h) * k, y + h); close()
        }
        drawPath(p, brush, alpha = alpha)
    }
}

private fun DrawScope.tresPassadas() {
    drawRect(Brand.Ink)
    val s = minOf(sx, sy) * 3.6f
    val ox = size.width / 2 - 63 * s
    val oy = size.height / 2 - 51 * s
    fun bar(vararg pts: Float, color: Color, alpha: Float = 1f) {
        val p = Path()
        for (i in pts.indices step 2) {
            val x = ox + pts[i] * s
            val y = oy + pts[i + 1] * s
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, color, alpha = alpha)
    }
    bar(24f, 82f, 40f, 82f, 49f, 50f, 33f, 50f, color = Steel)
    bar(46f, 82f, 62f, 82f, 76f, 34f, 60f, 34f, color = Steel)
    bar(68f, 82f, 84f, 82f, 102f, 20f, 86f, 20f, color = Brand.Lime, alpha = 0.18f)
}

private fun DrawScope.grade() {
    drawRect(Brand.Ink)
    drawRect(
        Brush.radialGradient(
            listOf(Brand.Coral.copy(alpha = 0.35f), Brand.Coral.copy(alpha = 0f)),
            center = Offset(size.width / 2, size.height * 0.45f),
            radius = maxOf(size.width, size.height) * 0.55f,
        )
    )
    val step = 15 * sx
    val r = 1.1f * sx
    var x = 0f
    while (x <= size.width) {
        var y = 0f
        while (y <= size.height) {
            drawCircle(Line, radius = r, center = Offset(x, y))
            y += step
        }
        x += step
    }
}

private fun DrawScope.amanhecer() {
    drawRect(Brush.verticalGradient(0f to Brand.Ink, 0.55f to Dusk, 1f to Color(0xFF8A2A22)))
    val horizon = 372 * sy
    val r = 92 * sx
    drawCircle(
        Brush.verticalGradient(listOf(Brand.Lime, Brand.Coral), startY = horizon - r, endY = horizon + r),
        radius = r, center = Offset(size.width / 2, horizon), alpha = 0.9f,
    )
    var i = 0
    var y = 330 * sy
    while (y < 470 * sy) {
        drawRect(Dusk, topLeft = Offset(0f, y), size = Size(size.width, (3 + i) * sy))
        y += 14 * sy; i++
    }
    drawRect(Brand.Ink.copy(alpha = 0.55f), topLeft = Offset(0f, horizon), size = Size(size.width, size.height - horizon))
    drawLine(Brand.Lime, Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = 2 * sy)
}

/** Fundo coral com o lema vazado em letras grandes e o filete lima. */
@Composable
private fun CoralBackground(modifier: Modifier) {
    BoxWithConstraints(modifier.clipToBounds()) {
        val s = maxWidth.value / 270f
        val density = LocalDensity.current
        val style = remember(s) {
            PassadaType.display.copy(
                fontSize = (92 * s).sp, lineHeight = (74 * s).sp, color = Color.White.copy(alpha = 0.28f),
                drawStyle = Stroke(width = with(density) { (1.6f * s).dp.toPx() }),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brand.Coral)
            band(205 * sx, 10 * sx, Brand.Lime)
        }
        Column(Modifier.offset(x = (-8 * s).dp, y = (70 * s).dp)) {
            listOf("CADA", "PASSADA", "CONTA").forEach { w ->
                androidx.compose.material3.Text(w, style = style, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Prévia pequena de um fundo para a barra de escolha. */
@Composable
fun ShareDesignThumb(design: ShareDesign, modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds()) { ShareDesignBackground(design, Modifier.fillMaxSize()) }
}

