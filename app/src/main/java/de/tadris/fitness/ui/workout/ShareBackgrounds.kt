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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import de.tadris.fitness.R
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaType
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

enum class ShareDesign {
    PULSO, PISTA, TOPOGRAFIA, VELOCIDADE, TRES_PASSADAS, CORAL,
    ASFALTO, NASCER, QUILOMETRO, ALTIMETRIA, PARCIAIS, CHEGADA, RETICULA, LIMA, NOTURNO,
}

/**
 * Dados do treino que alguns fundos desenham: a distância gigante (Quilômetro), o perfil de
 * elevação (Altimetria) e o ritmo de cada km (Parciais). Os demais ignoram.
 */
data class ShareBgData(
    val distance: String = "",
    val elevations: List<Double> = emptyList(),
    val peak: String = "",
    val splitPaces: List<Double> = emptyList(),
)

/** Dados do treino aberto, para os fundos (e as prévias) que desenham números do próprio treino. */
val LocalShareBgData = androidx.compose.runtime.staticCompositionLocalOf { ShareBgData() }

private val Line = Color(0xFF2C323C)
private val S2 = Color(0xFF232831)
private val Steel = Brand.Steel
private val SteelLine = Color(0xFF3A4250)

/** Fundos claros pedem o percurso em branco com contorno escuro e textos em tinta. */
val ShareDesign.isLight get() = this == ShareDesign.CORAL || this == ShareDesign.LIMA

/** Textos que os fundos desenham, já traduzidos. */
private class BgTexts(val coral: List<String>, val lima: List<String>, val finish: String, val peak: String, val km: String)

/**
 * Desenha o fundo escolhido. As medidas vêm de um quadro de 270 × 480 (a proposta) e são
 * esticadas para o tamanho real, então o mesmo desenho serve para a prévia pequena e a imagem final.
 * Todo texto é medido e reduzido para caber na largura: nunca sai cortado, em tela nenhuma.
 */
@Composable
fun ShareDesignBackground(design: ShareDesign, modifier: Modifier = Modifier, data: ShareBgData = LocalShareBgData.current) {
    val measurer = rememberTextMeasurer()
    val texts = BgTexts(
        coral = stringResource(R.string.share_bg_coral_words).split('|'),
        lima = stringResource(R.string.share_bg_lima_words).split('|'),
        finish = stringResource(R.string.share_bg_finish),
        peak = stringResource(R.string.share_bg_peak),
        km = stringResource(R.string.share_bg_km),
    )
    Canvas(modifier.clipToBounds()) {
        when (design) {
            ShareDesign.PULSO -> pulso()
            ShareDesign.PISTA -> pista()
            ShareDesign.TOPOGRAFIA -> topografia()
            ShareDesign.VELOCIDADE -> velocidade()
            ShareDesign.TRES_PASSADAS -> tresPassadas()
            ShareDesign.CORAL -> coral(measurer, texts.coral)
            ShareDesign.ASFALTO -> asfalto()
            ShareDesign.NASCER -> nascer()
            ShareDesign.QUILOMETRO -> quilometro(measurer, data.distance)
            ShareDesign.ALTIMETRIA -> altimetria(measurer, data, texts.peak)
            ShareDesign.PARCIAIS -> parciais(measurer, data.splitPaces, texts.km)
            ShareDesign.CHEGADA -> chegada(measurer, texts.finish)
            ShareDesign.RETICULA -> reticula()
            ShareDesign.LIMA -> lima(measurer, texts.lima)
            ShareDesign.NOTURNO -> noturno()
        }
    }
}

private val DrawScope.sx get() = size.width / 270f
private val DrawScope.sy get() = size.height / 480f
private val DrawScope.sm get() = min(sx, sy)
private val K16 = tan(Math.toRadians(16.0)).toFloat()

/** Faixa inclinada a 16°, como a assinatura da marca. */
private fun DrawScope.band(x: Float, w: Float, color: Color, alpha: Float = 1f) {
    val dx = size.height * tan(Math.toRadians(16.0)).toFloat()
    val p = Path().apply {
        moveTo(x + dx, 0f); lineTo(x + dx + w, 0f); lineTo(x + w, size.height); lineTo(x, size.height); close()
    }
    drawPath(p, color, alpha = alpha)
}

/** Paralelogramo inclinado a 16° (topo deslocado para a direita). */
private fun DrawScope.skewRect(x: Float, y: Float, w: Float, h: Float, color: Color, alpha: Float = 1f) {
    val p = Path().apply {
        moveTo(x + h * K16, y); lineTo(x + w + h * K16, y); lineTo(x + w, y + h); lineTo(x, y + h); close()
    }
    drawPath(p, color, alpha = alpha)
}

// ---------- texto que cabe ----------

private val Display = PassadaType.display

/**
 * Mede [text] no tamanho [px] e, se passar de [maxWidth], reduz até caber. Retorna o tamanho
 * final em px, para várias linhas poderem usar o mesmo (o menor entre elas).
 */
private fun DrawScope.fitSize(measurer: TextMeasurer, text: String, style: TextStyle, px: Float, maxWidth: Float): Float {
    if (text.isBlank()) return px
    val w = measurer.measure(text, style.copy(fontSize = px.toSp(), lineHeight = px.toSp()), softWrap = false, maxLines = 1).size.width
    return if (w <= maxWidth) px else px * maxWidth / w * 0.98f
}

private fun DrawScope.drawTextLine(
    measurer: TextMeasurer, text: String, style: TextStyle, px: Float, topLeft: Offset,
) = measurer.measure(text, style.copy(fontSize = px.toSp(), lineHeight = px.toSp()), softWrap = false, maxLines = 1, overflow = TextOverflow.Clip).also {
    drawText(it, topLeft = topLeft)
}

/** Palavras grandes e vazadas, todas do mesmo tamanho, empilhadas a partir de [top] (ou até [bottom]). */
private fun DrawScope.outlinedWords(
    measurer: TextMeasurer, words: List<String>, color: Color, basePx: Float,
    left: Float, maxWidth: Float, top: Float? = null, bottom: Float? = null,
) {
    val style = Display.copy(color = color, drawStyle = Stroke(width = 1.6f * sm))
    val px = words.minOf { fitSize(measurer, it, style, basePx, maxWidth) }
    val step = px * 0.82f
    val total = step * (words.size - 1) + px
    var y = top ?: ((bottom ?: size.height) - total)
    words.forEach { w -> drawTextLine(measurer, w, style, px, Offset(left, y)); y += step }
}

// ---------- desenhos originais ----------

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
    // o "S" do ícone gigante ao fundo, vazado: um traço em aço e um eco coral apagado
    drawRect(Brand.Ink)
    val side = minOf(sx, sy) * 3.4f * 112f
    val o = Offset(size.width / 2 - side / 2, size.height / 2 - side / 2)
    drawStrideS(side, o + Offset(8 * sx, 0f), color = Brand.Coral, alpha = 0.18f, strokeScale = 0.6f)
    drawStrideS(side, o, color = SteelLine, strokeScale = 0.6f)
}

private fun DrawScope.coral(measurer: TextMeasurer, words: List<String>) {
    drawRect(Brand.Coral)
    band(205 * sx, 10 * sx, Brand.Lime)
    outlinedWords(measurer, words, Color.White.copy(alpha = 0.28f), 92 * sm, 10 * sx, size.width - 20 * sx, top = 70 * sy)
}

// ---------- novos ----------

private fun DrawScope.asfalto() {
    drawRect(Color(0xFF15181D))
    val rnd = Random(3)
    val grains = listOf(Color(0xFF1E2229), Color(0xFF0B0D10), Color(0xFF252A32))
    repeat(900) {
        drawCircle(grains[rnd.nextInt(3)], radius = (0.4f + rnd.nextFloat() * 0.9f) * sm,
            center = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
    }
    // faixa de pedestre inclinada, uma listra em lima
    for (i in 0 until 7) {
        skewRect((-30 + i * 44) * sx, 372 * sy, 26 * sx, 108 * sy, if (i == 3) Brand.Lime else Color(0xFFE9ECEF), if (i == 3) 1f else 0.9f)
    }
    var x = 0f
    while (x < size.width) {
        drawRect(Brand.Coral, Offset(x, 350.5f * sy), Size(18 * sx, 3 * sy)); x += 28 * sx
    }
}

private fun DrawScope.nascer() {
    drawRect(Brush.verticalGradient(
        0f to Brand.Ink, 0.55f to Color(0xFF3A1714), 0.8f to Brand.Coral, 1f to Color(0xFFFFB347),
    ))
    val c = Offset(135 * sx, 390 * sy)
    val r = 88 * sm
    drawCircle(Color(0xFFFFD15C), radius = r, center = c, alpha = 0.95f)
    val sun = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    clipPath(sun) {
        for (i in 0 until 7) drawRect(Brand.Coral, Offset(0f, (330 + i * 14) * sy), Size(size.width, (2 + i * 1.4f) * sy))
    }
    drawRect(Brand.Ink, Offset(0f, 436 * sy), Size(size.width, size.height - 436 * sy), alpha = 0.85f)
    drawRect(Brand.Lime, Offset(0f, 435 * sy), Size(size.width, 2 * sy))
}

private fun DrawScope.quilometro(measurer: TextMeasurer, distance: String) {
    drawRect(Brand.Ink)
    band(232 * sx, 10 * sx, Brand.Lime)
    val text = distance.trim().ifEmpty { "0 km" }
    val cut = text.lastIndexOf(' ')
    val number = if (cut > 0) text.substring(0, cut) else text
    val unit = if (cut > 0) text.substring(cut + 1).uppercase() else ""
    val numStyle = Display.copy(color = SteelLine, drawStyle = Stroke(width = 1.6f * sm), letterSpacing = (-0.03f).em())
    val px = fitSize(measurer, number, numStyle, 230 * sm, size.width - 16 * sx)
    val numLayout = drawTextLine(measurer, number, numStyle, px, Offset(8 * sx, 150 * sy))
    if (unit.isNotEmpty()) {
        val uStyle = Display.copy(color = Brand.Coral, drawStyle = Stroke(width = 1.4f * sm))
        val upx = fitSize(measurer, unit, uStyle, min(70 * sm, px * 0.35f), size.width * 0.45f)
        val uw = measurer.measure(unit, uStyle.copy(fontSize = upx.toSp(), lineHeight = upx.toSp()), softWrap = false, maxLines = 1).size.width
        drawTextLine(measurer, unit, uStyle, upx, Offset(max(8 * sx, size.width - uw - 16 * sx), 150 * sy + numLayout.size.height * 0.92f))
    }
}

private fun TextUnitEm(v: Float) = androidx.compose.ui.unit.TextUnit(v, androidx.compose.ui.unit.TextUnitType.Em)
private fun Float.em() = TextUnitEm(this)

/** Perfil de elevação reduzido a no máximo [n] pontos e normalizado para 0..1. */
private fun profile(values: List<Double>, n: Int = 48): List<Float> {
    val fallback = listOf(12, 14, 18, 25, 31, 29, 36, 44, 52, 49, 45, 51, 60, 66, 63, 57, 50, 46, 40, 43, 48, 41, 34, 28, 24, 20, 17, 15).map { it.toDouble() }
    val src = values.filter { !it.isNaN() }.takeIf { it.size >= 2 && (it.max() - it.min()) >= 3.0 } ?: fallback
    val step = max(1, src.size / n)
    val pts = src.filterIndexed { i, _ -> i % step == 0 }.let { if (it.last() != src.last()) it + src.last() else it }
    val lo = pts.min(); val hi = pts.max()
    return pts.map { ((it - lo) / (hi - lo)).toFloat() }
}

private fun DrawScope.altimetria(measurer: TextMeasurer, data: ShareBgData, peakFmt: String) {
    drawRect(Brand.Ink)
    val p = profile(data.elevations)
    fun yAt(v: Float, off: Float, amp: Float) = size.height - off * sy - v * amp * sy
    fun layer(off: Float, amp: Float, color: Color) {
        val path = Path().apply {
            moveTo(0f, size.height)
            p.forEachIndexed { i, v -> lineTo(i * size.width / (p.size - 1), yAt(v, off, amp)) }
            lineTo(size.width, size.height); close()
        }
        drawPath(path, color)
    }
    layer(30f, 145f, S2); layer(10f, 105f, Color(0xFF3A1A17)); layer(-6f, 72f, Brand.Coral)
    val line = Path().apply { p.forEachIndexed { i, v -> val x = i * size.width / (p.size - 1); val y = yAt(v, 30f, 145f); if (i == 0) moveTo(x, y) else lineTo(x, y) } }
    drawPath(line, Brand.Lime, style = Stroke(width = 2 * sm))
    if (data.peak.isNotEmpty()) {
        val i = p.indexOf(p.max())
        val px = i * size.width / (p.size - 1)
        val py = yAt(1f, 30f, 145f)
        drawCircle(Brand.Lime, 4 * sm, Offset(px, py))
        val label = peakFmt.format(data.peak).uppercase()
        val style = TextStyle(color = Brand.Lime, fontWeight = FontWeight.Bold)
        val fs = fitSize(measurer, label, style, 10 * sm, size.width * 0.6f)
        val w = measurer.measure(label, style.copy(fontSize = fs.toSp()), softWrap = false, maxLines = 1).size.width
        val lx = if (px + 8 * sm + w < size.width - 6 * sx) px + 8 * sm else px - 8 * sm - w
        drawTextLine(measurer, label, style, fs, Offset(max(4 * sx, lx), py - 18 * sm))
    }
}

private fun DrawScope.parciais(measurer: TextMeasurer, paces: List<Double>, kmFmt: String) {
    drawRect(Brand.Ink)
    val v = paces.filter { it.isFinite() && it > 0 }.ifEmpty { listOf(12.6, 12.1, 11.9, 12.4, 12.0, 11.5, 12.8) }.takeLast(20)
    val best = v.min(); val worst = v.max(); val span = max(worst - best, 0.01)
    val bw = size.width / v.size
    val labelEvery = max(1, (v.size + 9) / 10)
    val style = TextStyle(color = Color(0xFFAEB5BF), fontWeight = FontWeight.SemiBold)
    v.forEachIndexed { i, pace ->
        val h = (70 + ((worst - pace) / span) * 120).toFloat() * sy
        val c = when { pace == best -> Brand.Lime; i == v.lastIndex -> Brand.Coral; else -> S2 }
        skewRect(i * bw + 4 * sx, size.height - h, bw - 10 * sx, h, c, if (c == S2) 0.9f else 1f)
        if (i % labelEvery == 0) {
            val label = kmFmt.format(i + 1)
            val fs = fitSize(measurer, label, style, 9 * sm, bw - 4 * sx)
            drawTextLine(measurer, label, style, fs, Offset(i * bw + 6 * sx, size.height - h - 14 * sm))
        }
    }
}

private fun DrawScope.chegada(measurer: TextMeasurer, finish: String) {
    drawRect(Brand.Ink)
    val sq = 14 * sm
    val k = -K16
    val y0 = 360 * sy
    for (r in 0 until 4) for (c in -5 until (size.width / sq).toInt() + 6) {
        if ((r + c) % 2 != 0) continue
        val x = c * sq; val y = y0 + r * sq
        val path = Path().apply {
            moveTo(x, y + x * k); lineTo(x + sq, y + (x + sq) * k); lineTo(x + sq, y + sq + (x + sq) * k); lineTo(x, y + sq + x * k); close()
        }
        drawPath(path, Color(0xFFE9ECEF))
    }
    val tape = Path().apply {
        moveTo(-10 * sx, 340 * sy); cubicTo(80 * sx, 330 * sy, 190 * sx, 352 * sy, 280 * sx, 334 * sy)
    }
    drawPath(tape, Brand.Coral, style = Stroke(width = 6 * sm))
    val style = Display.copy(color = Brand.Lime)
    val fs = fitSize(measurer, finish, style, 22 * sm, size.width - 36 * sx)
    drawTextLine(measurer, finish, style, fs, Offset(18 * sx, 432 * sy))
}

private fun DrawScope.reticula() {
    drawRect(Brush.linearGradient(listOf(Brand.Ink, Color(0xFF1A0D0C)), Offset.Zero, Offset(size.width, size.height)))
    val step = 9 * sm
    var j = 0
    var y = 0f
    while (y < size.height + step) {
        var x = if (j % 2 == 1) step / 2 else 0f
        while (x < size.width + step) {
            val t = ((x / size.width * 0.5f + y / size.height) * 0.9f - 0.15f).coerceIn(0f, 1f)
            val r = t * 4.2f * sm
            if (r > 0.3f * sm) drawCircle(Brand.Coral, r, Offset(x, y))
            x += step
        }
        y += step; j++
    }
    band(222 * sx, 6 * sx, Brand.Lime)
}

private fun DrawScope.lima(measurer: TextMeasurer, words: List<String>) {
    drawRect(Brand.Lime)
    band(205 * sx, 10 * sx, Brand.Ink)
    outlinedWords(measurer, words, Brand.Ink.copy(alpha = 0.28f), 78 * sm, 6 * sx, size.width - 12 * sx, bottom = size.height - 14 * sy)
}

private fun DrawScope.noturno() {
    drawRect(Color(0xFF0A0E1A))
    val street = Color(0xFF1A2234)
    rotate(-16f, Offset(size.width / 2, size.height / 2)) {
        val g = 24 * sm
        var i = -12
        while (i * g < size.width + size.height) {
            drawLine(street, Offset(i * g, -size.height), Offset(i * g, 2 * size.height), strokeWidth = (if (i % 4 == 0) 3f else 1f) * sm)
            drawLine(street, Offset(-size.width, i * g), Offset(2 * size.width, i * g), strokeWidth = (if (i % 5 == 0) 3f else 1f) * sm)
            i++
        }
    }
    val rnd = Random(11)
    val lights = listOf(Brand.Lime, Color(0xFFFFD15C), Color(0xFF7CC4FF))
    repeat(70) {
        drawCircle(lights[rnd.nextInt(3)], (0.6f + rnd.nextFloat()) * sm,
            Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), alpha = 0.3f + rnd.nextFloat() * 0.6f)
    }
}

/** Prévia pequena de um fundo para a barra de escolha. */
@Composable
fun ShareDesignThumb(design: ShareDesign, modifier: Modifier = Modifier, data: ShareBgData = LocalShareBgData.current) {
    Box(modifier.clipToBounds()) { ShareDesignBackground(design, Modifier.fillMaxSize(), data) }
}
