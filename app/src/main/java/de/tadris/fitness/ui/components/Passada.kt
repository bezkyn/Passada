/*
 * Copyright (c) 2026 Passada contributors
 *
 * This file is part of Passada, a fork of FitoTrack.
 *
 * This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package de.tadris.fitness.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlin.math.tan

/** Ângulo da assinatura diagonal do Passada. */
const val PASSADA_SKEW_DEGREES = 16f

/** Paralelogramo inclinado (para botões, tags e barras). */
class SkewShape(private val degrees: Float = 12f, private val corner: Dp = 3.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val dx = size.height * tan(Math.toRadians(degrees.toDouble())).toFloat()
        val path = Path().apply {
            moveTo(dx, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - dx, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Cartão padrão: superfície com borda fina, cantos de 18 dp. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PassadaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val clickMod = if (onClick != null || onLongClick != null) {
        Modifier.clip(shape).combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick)
    } else Modifier
    Surface(
        modifier = modifier.then(clickMod),
        shape = shape,
        color = if (PassadaTheme.colors.glass) PassadaTheme.colors.s1 else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (PassadaTheme.colors.glass) PassadaTheme.colors.line else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/** Faixa coral inclinada + filete lima no canto direito: assinatura visual do Passada. */
fun Modifier.diagonalAccent(stripeWidth: Dp = 110.dp, limeWidth: Dp = 12.dp, gap: Dp = 14.dp): Modifier = drawBehind {
    val dx = size.height * tan(Math.toRadians(PASSADA_SKEW_DEGREES.toDouble())).toFloat()
    val sw = stripeWidth.toPx()
    val lw = limeWidth.toPx()
    val g = gap.toPx()
    fun band(right: Float, width: Float, color: Color) {
        val path = Path().apply {
            moveTo(right - width + dx, 0f)
            lineTo(right + dx, 0f)
            lineTo(right, size.height)
            lineTo(right - width, size.height)
            close()
        }
        drawPath(path, color)
    }
    band(size.width + 30.dp.toPx(), sw, Brand.Coral)
    band(size.width + 30.dp.toPx() - sw - g, lw, Brand.Lime)
}

/** Ícone dentro de um quadrado na mesma cor, com 16% de opacidade. */
@Composable
fun IconTile(
    painter: Painter,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = size * 0.55f,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter = painter, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Rótulo em caixa alta acima de números. */
@Composable
fun PassadaLabel(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text = text.uppercase(), style = PassadaType.label, color = color, modifier = modifier)
}

/** Título de seção em Barlow Condensed itálico, caixa alta. */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = text.uppercase(), style = PassadaType.title2, color = MaterialTheme.colorScheme.onSurface)
        if (action != null) Row(verticalAlignment = Alignment.CenterVertically, content = action)
    }
}

/**
 * Número grande no estilo Pulso. Se [value] vier com a unidade no fim ("4,98 km"),
 * a unidade sai menor e em cor secundária.
 */
@Composable
fun MetricNumber(
    value: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PassadaType.numberL,
    color: Color = MaterialTheme.colorScheme.onSurface,
    unitColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val trimmed = value.trim()
    val split = trimmed.lastIndexOf(' ')
    val number = if (split > 0) trimmed.substring(0, split) else trimmed
    val unit = if (split > 0) trimmed.substring(split + 1) else ""
    val text = buildAnnotatedString {
        append(number)
        if (unit.isNotEmpty() && unit.any { it.isLetter() || it == '/' }) {
            withStyle(SpanStyle(fontSize = style.fontSize * 0.45f, color = unitColor, fontWeight = FontWeight.Bold)) {
                append(" ")
                append(unit.uppercase())
            }
        } else if (unit.isNotEmpty()) {
            append(" "); append(unit)
        }
    }
    Text(text = text, style = style, color = color, modifier = modifier, maxLines = 1)
}

/** Métrica com rótulo em cima e número embaixo. */
@Composable
fun LabeledMetric(label: String, value: String, modifier: Modifier = Modifier, style: TextStyle = PassadaType.numberM) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        MetricNumber(value = value, style = style)
    }
}

/** Cartão de métrica: ícone colorido, rótulo e número. */
@Composable
fun MetricCard(
    painter: Painter,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    PassadaCard(modifier = modifier, contentPadding = 12.dp) {
        IconTile(painter = painter, tint = tint, size = 34.dp)
        androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
        LabeledMetric(label = label, value = value, style = PassadaType.numberL)
    }
}

/** Tag inclinada em caixa alta (estado ou conquista; nunca como botão). */
@Composable
fun PassadaTag(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = PassadaTheme.colors.lime,
    content: Color = PassadaTheme.colors.onLime,
    icon: Painter? = null,
) {
    Row(
        modifier = modifier
            .clip(SkewShape(12f))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) Icon(painter = icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
        Text(text = text.uppercase(), style = PassadaType.tag, color = content, maxLines = 1)
    }
}

/** Barra inclinada (gráficos de barras, parciais, dias da semana). */
@Composable
fun SkewBar(width: Dp, height: Dp, color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(width, height).clip(SkewShape(10f, 2.dp)).background(color))
}

/** Desloca um ponto para desenhar paralelogramos em Canvas. */
fun skewOffset(height: Float, degrees: Float = 10f) = Offset(height * tan(Math.toRadians(degrees.toDouble())).toFloat(), 0f)
