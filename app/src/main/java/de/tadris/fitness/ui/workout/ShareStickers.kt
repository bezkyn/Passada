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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.RouteSample
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaType
import de.tadris.fitness.ui.workout.show.Split
import java.util.Date
import kotlin.math.tan

/** Figurinhas: imagens de fundo transparente para colar sobre uma foto (Stories, status). */
enum class StickerKind { ROUTE, STATS_ROUTE, ALL_STATS, SPLITS, PILLS, START_TIME, DAY, BAR }

/** Tudo o que as figurinhas precisam saber da atividade. */
data class StickerData(
    val metrics: List<ShareMetricSlot>,
    val samples: List<RouteSample>,
    val splits: List<Split>,
    val start: Long,
    val typeTitle: String,
)

private val Soft = Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 2f), blurRadius = 10f)

/**
 * Desenha uma figurinha num quadro de 270 × 480 multiplicado por [k] (k = 1 → 270 dp de largura).
 * O fundo é transparente: o que não for desenhado sai vazio no PNG.
 */
@Composable
fun StickerContent(kind: StickerKind, data: StickerData, k: Float, modifier: Modifier = Modifier) {
    fun u(v: Float): Dp = (v * k).dp
    fun t(v: Float): TextUnit = (v * k).sp
    val white = Color.White
    Box(modifier.size(u(270f), u(480f))) {
        when (kind) {
            StickerKind.ROUTE -> {
                RouteDrawing(data.samples, Modifier.fillMaxSize(), marginFraction = 0.12f)
                Wordmark(k, Modifier.align(Alignment.BottomStart).padding(u(18f)))
            }

            StickerKind.STATS_ROUTE -> Column(
                Modifier.fillMaxSize().padding(u(16f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                data.metrics.take(3).forEach { m ->
                    Label(m.label, k)
                    Value(m.value, t(40f), k)
                    Spacer(Modifier.height(u(10f)))
                }
                if (data.samples.size > 1) RouteDrawing(data.samples, Modifier.size(u(120f)), marginFraction = 0.06f)
                Spacer(Modifier.height(u(10f)))
                Wordmark(k)
            }

            StickerKind.ALL_STATS -> {
                if (data.samples.size > 1) RouteDrawing(data.samples, Modifier.fillMaxSize(), marginFraction = 0.16f)
                Column(
                    Modifier.fillMaxSize().padding(u(16f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Wordmark(k)
                    Spacer(Modifier.height(u(10f)))
                    data.metrics.forEach { m ->
                        Label(m.label, k)
                        Value(m.value, t(26f), k)
                        Spacer(Modifier.height(u(6f)))
                    }
                }
            }

            StickerKind.SPLITS -> Column(
                Modifier.fillMaxSize().padding(horizontal = u(18f)),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(R.string.sticker_splits).uppercase(),
                    style = PassadaType.title2.copy(fontSize = t(20f), shadow = Soft), color = white,
                )
                Spacer(Modifier.height(u(10f)))
                val shown = data.splits.take(14)
                val fastest = shown.filter { !it.partial }.minOfOrNull { it.paceMinPerKm } ?: shown.minOfOrNull { it.paceMinPerKm } ?: 1.0
                shown.forEach { s ->
                    val f = (fastest / s.paceMinPerKm).toFloat().coerceIn(0.2f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = u(2f))) {
                        Text("${s.index}", style = TextStyle(fontSize = t(11f), shadow = Soft), color = white, modifier = Modifier.width(u(18f)))
                        Box(Modifier.width(u(150f)).height(u(13f))) {
                            Box(
                                Modifier.fillMaxWidth(f).height(u(13f)).clip(SkewShape(16f, u(2f)))
                                    .background(if (s.paceMinPerKm == fastest) Brand.Lime else Brand.Coral)
                            )
                        }
                        Text(
                            paceText(s.paceMinPerKm), style = PassadaType.numberM.copy(fontSize = t(14f), shadow = Soft), color = white,
                            modifier = Modifier.padding(start = u(8f)),
                        )
                    }
                }
                Spacer(Modifier.height(u(12f)))
                Wordmark(k)
            }

            StickerKind.PILLS -> Column(
                Modifier.fillMaxSize().padding(u(14f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val context = LocalContext.current
                val date = Instance.getInstance(context).userDateTimeUtils.format(Date(data.start), "d MMM yyyy").uppercase()
                val pills = listOf("STRIDE · $date") + data.metrics.map { it.label.uppercase() + "  " + it.value.uppercase() }
                pills.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(u(6f)), modifier = Modifier.padding(vertical = u(3f))) {
                        row.forEach { Pill(it, k, highlight = it.startsWith("STRIDE")) }
                    }
                }
            }

            StickerKind.START_TIME -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val context = LocalContext.current
                val time = Instance.getInstance(context).userDateTimeUtils.formatTime(Date(data.start))
                Label(stringResource(R.string.sticker_start_time), k)
                Spacer(Modifier.height(u(6f)))
                Box(
                    Modifier.clip(SkewShape(12f, u(8f))).background(Brand.Coral).padding(horizontal = u(26f), vertical = u(4f)),
                ) {
                    Text(time, style = PassadaType.numberXL.copy(fontSize = t(48f), lineHeight = t(52f)), color = white)
                }
                Spacer(Modifier.height(u(8f)))
                Wordmark(k)
            }

            StickerKind.DAY -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val context = LocalContext.current
                val utils = Instance.getInstance(context).userDateTimeUtils
                Column(
                    Modifier.width(u(150f)).border(u(2f), white, RoundedCornerShape(u(10f))).padding(vertical = u(14f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Wordmark(k)
                    Spacer(Modifier.height(u(10f)))
                    StrideMarkCanvas(Modifier.size(u(44f)))
                    Spacer(Modifier.height(u(10f)))
                    Text(
                        utils.format(Date(data.start), "EEEE"), style = TextStyle(fontSize = t(18f), shadow = Soft),
                        color = white, textAlign = TextAlign.Center,
                    )
                    Text(
                        data.typeTitle + " · " + utils.format(Date(data.start), "d MMM"),
                        style = TextStyle(fontSize = t(11f), shadow = Soft), color = white.copy(alpha = 0.85f),
                    )
                }
            }

            StickerKind.BAR -> Column(
                Modifier.fillMaxSize().padding(horizontal = u(10f)),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = u(30f)).clip(RoundedCornerShape(u(14f)))
                        .background(Brand.Ink.copy(alpha = 0.78f)).stripe(k).padding(u(12f)),
                ) {
                    data.metrics.take(3).forEach { m ->
                        Column(Modifier.weight(1f)) {
                            Text(m.label.uppercase(), style = PassadaType.label.copy(fontSize = t(9f)), color = white.copy(alpha = 0.8f), maxLines = 1)
                            Text(m.value, style = PassadaType.numberM.copy(fontSize = t(17f)), color = white, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Faixa coral e filete lima na direita da barra, a assinatura da marca. */
private fun Modifier.stripe(k: Float): Modifier = drawBehind {
    val dx = size.height * tan(Math.toRadians(16.0)).toFloat()
    fun band(right: Float, w: Float, c: Color) {
        val p = Path().apply {
            moveTo(right - w + dx, 0f); lineTo(right + dx, 0f); lineTo(right, size.height); lineTo(right - w, size.height); close()
        }
        drawPath(p, c)
    }
    band(size.width + 6 * k * density, 34 * k * density, Brand.Coral)
    band(size.width - 36 * k * density, 5 * k * density, Brand.Lime)
}

@Composable
private fun Label(text: String, k: Float) {
    Text(text.uppercase(), style = PassadaType.label.copy(fontSize = (10 * k).sp, shadow = Soft), color = Color.White.copy(alpha = 0.9f))
}

@Composable
private fun Value(text: String, size: TextUnit, k: Float) {
    de.tadris.fitness.ui.components.MetricNumber(
        value = text,
        style = PassadaType.numberXL.copy(fontSize = size, lineHeight = size * 1.05f, shadow = Soft),
        color = Color.White,
        unitColor = Color.White.copy(alpha = 0.85f),
    )
}

@Composable
private fun Pill(text: String, k: Float, highlight: Boolean) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        style = PassadaType.tag.copy(fontSize = (10 * k).sp),
        color = if (highlight) Brand.Ink else Color.White,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(if (highlight) Brand.Lime else Color.Black.copy(alpha = 0.25f))
            .border((1.2f * k).dp, if (highlight) Brand.Lime else Color.White, shape)
            .padding(horizontal = (9 * k).dp, vertical = (4 * k).dp),
    )
}

/** "S STRIDE": símbolo e nome, em branco. */
@Composable
private fun Wordmark(k: Float, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StrideMarkCanvas(Modifier.size((18 * k).dp))
        Spacer(Modifier.width((6 * k).dp))
        Text(
            "STRIDE",
            style = PassadaType.title2.copy(fontSize = (17 * k).sp, lineHeight = (18 * k).sp, shadow = Soft),
            color = Color.White,
        )
    }
}

/** Contorno do "S" do ícone (o mesmo de logo_small.xml, gerado por tools/gen_app_icon.py), no quadro de 112. */
private val STRIDE_S = PathParser().parsePathString("M35.81 74.34Q35.81 73.51 36 71.85L36.27 69Q36.37 68.54 36.73 68.21Q37.1 67.89 37.56 67.89H50.01Q51.02 67.89 51.02 69L50.75 71.12L50.65 72.04Q50.65 73.79 51.53 74.85Q52.41 75.91 53.79 75.91Q55.54 75.91 56.78 74.48Q58.03 73.05 58.03 70.75Q58.03 69 56.6 67.34Q55.17 65.68 51.11 62.36Q47.24 59.23 44.94 56.92Q42.63 54.62 40.93 51.25Q39.22 47.89 39.22 43.56Q39.22 37.56 41.9 32.86Q44.57 28.16 49.27 25.58Q53.97 23 59.87 23Q67.34 23 71.76 27.19Q76.19 31.39 76.19 38.39Q76.19 39.22 76 41.07L75.73 43.28Q75.63 43.74 75.27 44.06Q74.9 44.39 74.44 44.39H62.08Q61.07 44.39 61.07 43.28L61.44 40.7Q61.62 38.67 60.75 37.38Q59.87 36.09 58.21 36.09Q56.46 36.09 55.22 37.66Q53.97 39.22 53.97 41.62Q53.97 43.56 55.4 45.35Q56.83 47.15 60.61 50.28Q65.31 54.25 67.66 56.69Q70.01 59.13 71.44 61.95Q72.87 64.76 72.87 68.35Q72.87 69.09 72.68 70.93Q71.67 79.23 66 84.11Q60.33 89 52.13 89Q44.57 89 40.19 84.99Q35.81 80.98 35.81 74.34Z").toPath()

/**
 * Desenha o "S" vazado do ícone num quadro de [side] px a partir de [topLeft].
 * [color] é a cor do traço; [strokeScale] engrossa ou afina o traço.
 */
internal fun DrawScope.drawStrideS(
    side: Float,
    topLeft: Offset = Offset.Zero,
    color: Color = Brand.Coral,
    alpha: Float = 1f,
    strokeScale: Float = 1f,
) {
    val s = side / 112f
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(s, s, pivot = Offset.Zero)
    }) {
        drawPath(STRIDE_S, color, alpha = alpha, style = Stroke(width = 7f * strokeScale, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** Ícone Stride ("S" vazado) no quadrado arredondado tinta, igual ao ícone do app. */
@Composable
fun StrideMarkCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / 112f
        drawRoundRect(Brand.Ink, size = Size(size.width, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(28 * s, 28 * s))
        drawStrideS(size.width)
    }
}

/** Xadrez cinza que indica transparência, só na prévia (não sai na figurinha). */
fun Modifier.checkerboard(cell: Dp = 10.dp): Modifier = drawBehind {
    val c = cell.toPx()
    drawRect(Color(0xFF3A3F47))
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else c
        while (x < size.width) {
            drawRect(Color(0xFF2C3037), topLeft = Offset(x, y), size = Size(c, c))
            x += 2 * c
        }
        y += c; row++
    }
}

private fun paceText(minPerKm: Double): String {
    val total = (minPerKm * 60).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

