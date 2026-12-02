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

/** Pontos do símbolo Stride (S inclinado a 16° e dois rastros), num quadro de 112 × 112. */
internal val STRIDE_S = floatArrayOf(47.93f, 28.12f, 93.85f, 28.12f, 90.09f, 41.24f, 57.29f, 41.24f, 54.94f, 49.44f, 84.46f, 49.44f, 74.58f, 83.88f, 28.66f, 83.88f, 32.43f, 70.76f, 65.23f, 70.76f, 67.58f, 62.56f, 38.06f, 62.56f)
internal val STRIDE_T1 = floatArrayOf(19.56f, 52.72f, 32.68f, 52.72f, 31.27f, 57.64f, 18.15f, 57.64f)
internal val STRIDE_T2 = floatArrayOf(20.02f, 62.56f, 29.04f, 62.56f, 27.63f, 67.48f, 18.61f, 67.48f)

internal fun strideShape(pts: FloatArray, s: Float, ox: Float = 0f, oy: Float = 0f): Path = Path().apply {
    for (i in pts.indices step 2) {
        val x = ox + pts[i] * s
        val y = oy + pts[i + 1] * s
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Símbolo Stride num quadrado coral: S branco e rastros lima. */
@Composable
fun StrideMarkCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / 112f
        drawRoundRect(Brand.Coral, size = Size(size.width, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(28 * s, 28 * s))
        drawPath(strideShape(STRIDE_S, s), Color.White)
        drawPath(strideShape(STRIDE_T1, s), Brand.Lime)
        drawPath(strideShape(STRIDE_T2, s), Brand.Lime)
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

