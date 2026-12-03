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

package de.tadris.fitness.ui.theme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.fillMaxSize
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import de.tadris.fitness.Instance

private val lightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

private val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

@Immutable
data class ColorFamily(
    val color: Color,
    val onColor: Color,
    val colorContainer: Color,
    val onColorContainer: Color
)

val unspecified_scheme = ColorFamily(
    Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified
)

/** Tokens extras do Passada (cores de métricas, destaques). Use `PassadaTheme.colors`. */
val LocalPassadaColors = staticCompositionLocalOf { PassadaDark }

object PassadaTheme {
    val colors: PassadaColors
        @Composable @ReadOnlyComposable get() = LocalPassadaColors.current
}

/** Valores da preferência "themeSetting". */
object ThemeSetting {
    const val SYSTEM = "0"
    const val DARK = "1"
    const val LIGHT = "2"
    const val OLED = "3"
    const val GLASS = "4"
}

/** Fundo do tema Vidro: tinta com manchas de cor bem desfocadas (gradientes radiais). */
@Composable
fun GlassBackdrop(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.fillMaxSize().glassBackdrop()
    ) { content() }
}

/**
 * O mesmo fundo do Vidro como modificador opaco, para telas que se sobrepõem a outras
 * (ex.: concluir treino por cima da gravação), onde o fundo transparente deixaria vazar a tela de baixo.
 */
fun androidx.compose.ui.Modifier.glassBackdrop(): androidx.compose.ui.Modifier = drawBehind {
    drawRect(Brand.Ink)
    fun blob(c: Color, alpha: Float, cx: Float, cy: Float, r: Float) = drawCircle(
        androidx.compose.ui.graphics.Brush.radialGradient(
            listOf(c.copy(alpha = alpha), c.copy(alpha = alpha * 0.45f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(cx, cy), radius = r,
        ),
        radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy),
    )
    val w = size.width; val h = size.height; val m = minOf(w, h)
    blob(Brand.Coral, 0.42f, w * 0.95f, h * 0.04f, m * 0.95f)
    blob(Color(0xFF3D5AFE), 0.30f, w * 0.0f, h * 0.45f, m * 0.9f)
    blob(Brand.Lime, 0.20f, w * 0.9f, h * 0.88f, m * 0.95f)
}

@Composable
fun PassadaTheme(
    content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val prefs = remember { Instance.getInstance(context).userPreferences }
  val themeSetting = remember { prefs.themeSetting }
  val useSystemColors = remember { prefs.useSystemColors }
  val systemDark = isSystemInDarkTheme()
  val oled = themeSetting == ThemeSetting.OLED
  val glass = themeSetting == ThemeSetting.GLASS
  val darkTheme = when (themeSetting) {
      ThemeSetting.DARK, ThemeSetting.OLED, ThemeSetting.GLASS -> true
      ThemeSetting.LIGHT -> false
      else -> systemDark
  }

  val baseScheme = when {
      !glass && useSystemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
          if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> darkScheme
      else -> lightScheme
  }
  val colorScheme = if (oled) baseScheme.copy(
      background = PassadaOled.bg,
      surface = PassadaOled.bg,
      surfaceDim = PassadaOled.bg,
      surfaceContainerLowest = PassadaOled.bg,
      surfaceContainerLow = Color(0xFF08090B),
      surfaceContainer = PassadaOled.s1,
      surfaceContainerHigh = PassadaOled.s2,
      surfaceContainerHighest = PassadaOled.line,
  ) else if (glass) baseScheme.copy(
      background = Color.Transparent,
      surface = Color.Transparent,
  ) else baseScheme

  val passadaColors = when {
      oled -> PassadaOled
      glass -> PassadaGlass
      darkTheme -> PassadaDark
      else -> PassadaLight
  }

  CompositionLocalProvider(LocalPassadaColors provides passadaColors) {
      MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = PassadaShapes,
        content = { if (glass) GlassBackdrop(content) else content() }
      )
  }
}

/** Nome antigo, mantido para não mexer em todas as telas de uma vez. */
@Composable
fun FitoTrackTheme(content: @Composable () -> Unit) = PassadaTheme(content)

/**
 * No tema Vidro as barras são translúcidas: a lista some suavemente ao passar por baixo delas,
 * em vez de aparecer misturada com o título ou com a barra inferior.
 */
@Composable
fun androidx.compose.ui.Modifier.glassScrollEdges(padding: androidx.compose.foundation.layout.PaddingValues): androidx.compose.ui.Modifier {
    if (!PassadaTheme.colors.glass) return this
    val fade = with(androidx.compose.ui.platform.LocalDensity.current) { 22.dp.toPx() }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val top = with(density) { padding.calculateTopPadding().toPx() }
    val bottom = with(density) { padding.calculateBottomPadding().toPx() }
    return this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val h = size.height
            if (h <= 0f) return@drawWithContent
            fun f(y: Float) = (y / h).coerceIn(0f, 1f)
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    f(top - 2f) to Color.Transparent,
                    f(top + fade) to Color.Black,
                    f(h - bottom - fade) to Color.Black,
                    f(h - bottom + 2f) to Color.Transparent,
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
}
