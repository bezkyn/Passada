package de.tadris.fitness.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.tadris.fitness.R

/** Barlow Condensed: números, títulos e tags (sempre em itálico no estilo Pulso). */
val Condensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold_italic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.barlow_condensed_extrabold_italic, FontWeight.ExtraBold, FontStyle.Italic),
)

/** Barlow: texto corrido, listas e botões. */
val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold),
)

private const val TABULAR = "tnum"

/** Estilos próprios do Passada, além da tipografia do Material. */
object PassadaType {
    val display = TextStyle(
        fontFamily = Condensed, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic,
        fontSize = 84.sp, lineHeight = 80.sp, fontFeatureSettings = TABULAR,
    )
    val numberXL = display.copy(fontSize = 58.sp, lineHeight = 56.sp)
    val numberL = display.copy(fontSize = 26.sp, lineHeight = 26.sp)
    val numberM = display.copy(fontSize = 20.sp, lineHeight = 20.sp)
    val title1 = display.copy(fontSize = 30.sp, lineHeight = 30.sp, fontFeatureSettings = null)
    val title2 = title1.copy(fontSize = 20.sp, lineHeight = 22.sp)
    val tag = TextStyle(
        fontFamily = Condensed, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic,
        fontSize = 13.sp, letterSpacing = 0.3.sp,
    )
    val label = TextStyle(
        fontFamily = Barlow, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp,
    )
}

private fun condensed(size: Int, line: Int) = TextStyle(
    fontFamily = Condensed, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic,
    fontSize = size.sp, lineHeight = line.sp,
)

private fun barlow(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
    fontFamily = Barlow, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
)

val AppTypography = Typography(
    displayLarge = condensed(57, 60),
    displayMedium = condensed(45, 48),
    displaySmall = condensed(36, 40),
    headlineLarge = condensed(32, 36),
    headlineMedium = condensed(28, 32),
    headlineSmall = condensed(24, 28),
    titleLarge = condensed(26, 30),
    titleMedium = barlow(17, 24, FontWeight.SemiBold),
    titleSmall = barlow(15, 20, FontWeight.SemiBold),
    bodyLarge = barlow(16, 24),
    bodyMedium = barlow(14, 20),
    bodySmall = barlow(12, 16),
    labelLarge = barlow(15, 20, FontWeight.SemiBold),
    labelMedium = barlow(12, 16, FontWeight.SemiBold, 0.3),
    labelSmall = barlow(11, 16, FontWeight.Medium, 0.3),
)

/** Cantos: tags 3, tiles 10, botões 14, cartões 18, folhas 26 (dp). */
val PassadaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)
