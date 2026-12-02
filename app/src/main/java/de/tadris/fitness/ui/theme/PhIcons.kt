package de.tadris.fitness.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import de.tadris.fitness.R

/**
 * Ícones do Stride (Font Awesome Free, CC BY 4.0, inclinados 10°) usados no lugar de `Icons.*` do Material.
 * Mesmos nomes do Material para facilitar a troca nas telas.
 */
object PhIcons {
    val ArrowBack: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_left)
    val ArrowForward: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_right)
    val Add: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_plus)
    val Delete: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_delete)
    val MoreVert: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_dots_three_vertical)
    val Settings: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_gear_six)
    val Share: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_share)
    val PlayArrow: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_resume)
    val Edit: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_edit)
    val DateRange: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_calendar)
    val Close: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_x)
    val Check: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_check)
    val ArrowDropDown: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ph_caret_down)
}
