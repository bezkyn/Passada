/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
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

package de.tadris.fitness.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Cores fixas da marca Passada (identidade "Pulso"). */
object Brand {
    val Coral = Color(0xFFFF4B3E)
    val Lime = Color(0xFFC6F432)
    val Ink = Color(0xFF0E1116)
    val Steel = Color(0xFF191D24)
    val Ice = Color(0xFFF4F6F8)
}

/**
 * Tokens do Passada que o Material 3 não cobre: textos de destaque e
 * uma cor fixa por métrica (distância, tempo, ritmo, velocidade, energia, altitude).
 */
@Immutable
data class PassadaColors(
    val isDark: Boolean,
    val bg: Color,
    val s1: Color,
    val s2: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val coral: Color,
    val coralText: Color,
    val lime: Color,
    val limeText: Color,
    val onLime: Color,
    val distance: Color,
    val time: Color,
    val pace: Color,
    val speed: Color,
    val energy: Color,
    val altitude: Color,
    val map: Color = Color(0xFF151920),
    val road: Color = Color(0xFF232933),
    /** Tema "Vidro": fundo com manchas de cor e superfícies translúcidas. */
    val glass: Boolean = false,
    /** Fundo sempre opaco, para painéis sobre o mapa e imagens exportadas. */
    val solid: Color = bg,
    /** Superfície opaca para folhas, diálogos e botões sobre o mapa (nunca translúcida). */
    val sheet: Color = s1,
)

val PassadaDark = PassadaColors(
    isDark = true,
    bg = Color(0xFF0E1116), s1 = Color(0xFF191D24), s2 = Color(0xFF232831), line = Color(0xFF2C323C),
    ink = Color(0xFFF4F6F8), muted = Color(0xFFA3ABB7), faint = Color(0xFF6F7785),
    coral = Brand.Coral, coralText = Color(0xFFFF7A6E),
    lime = Brand.Lime, limeText = Brand.Lime, onLime = Brand.Ink,
    distance = Color(0xFFFF7A6E), time = Color(0xFF7CC4FF), pace = Brand.Lime,
    speed = Color(0xFFB69CFF), energy = Color(0xFFFFB547), altitude = Color(0xFF4FD1C5),
)

val PassadaLight = PassadaColors(
    isDark = false,
    bg = Color(0xFFF4F6F8), s1 = Color(0xFFFFFFFF), s2 = Color(0xFFEBEEF2), line = Color(0xFFDCE1E7),
    ink = Color(0xFF0E1116), muted = Color(0xFF5A6270), faint = Color(0xFF8A919C),
    coral = Brand.Coral, coralText = Color(0xFFD42F22),
    lime = Brand.Lime, limeText = Color(0xFF4D7C0F), onLime = Brand.Ink,
    distance = Color(0xFFD42F22), time = Color(0xFF1D6FD1), pace = Color(0xFF4D7C0F),
    speed = Color(0xFF6D4BD8), energy = Color(0xFFB26A00), altitude = Color(0xFF0F8A80),
    map = Color(0xFFE9ECEF), road = Color(0xFFFFFFFF),
)

val PassadaOled = PassadaDark.copy(bg = Color(0xFF000000), solid = Color(0xFF000000), sheet = Color(0xFF111318), s1 = Color(0xFF111318), s2 = Color(0xFF1A1D23), line = Color(0xFF23272E))

/** Vidro: paleta Pulso sobre manchas coral, azul e lima, com cartões translúcidos (estilo Finan+). */
val PassadaGlass = PassadaDark.copy(
    glass = true,
    bg = Color.Transparent,
    solid = Color(0xFF0E1116),
    s1 = Color(0x17FFFFFF), s2 = Color(0x24FFFFFF), line = Color(0x26FFFFFF),
    muted = Color(0xFFB4BBC6), faint = Color(0xFF808896),
)

// ---- Material 3: tema escuro (padrão) ----
val primaryDark = Brand.Coral
val onPrimaryDark = Color(0xFFFFFFFF)
val primaryContainerDark = Color(0xFF4A1A15)
val onPrimaryContainerDark = Color(0xFFFFDAD5)
val secondaryDark = Brand.Lime
val onSecondaryDark = Brand.Ink
val secondaryContainerDark = Color(0xFF2A3317)
val onSecondaryContainerDark = Color(0xFFE4FBA0)
val tertiaryDark = Color(0xFF7CC4FF)
val onTertiaryDark = Brand.Ink
val tertiaryContainerDark = Color(0xFF17324A)
val onTertiaryContainerDark = Color(0xFFCFE8FF)
val errorDark = Color(0xFFFF8A80)
val onErrorDark = Color(0xFF3B0906)
val errorContainerDark = Color(0xFF5C1A15)
val onErrorContainerDark = Color(0xFFFFDAD5)
val backgroundDark = Brand.Ink
val onBackgroundDark = Brand.Ice
val surfaceDark = Brand.Ink
val onSurfaceDark = Brand.Ice
val surfaceVariantDark = Color(0xFF232831)
val onSurfaceVariantDark = Color(0xFFA3ABB7)
val outlineDark = Color(0xFF4A515C)
val outlineVariantDark = Color(0xFF2C323C)
val scrimDark = Color(0xFF000000)
val inverseSurfaceDark = Brand.Ice
val inverseOnSurfaceDark = Brand.Ink
val inversePrimaryDark = Color(0xFFD42F22)
val surfaceDimDark = Brand.Ink
val surfaceBrightDark = Color(0xFF2C323C)
val surfaceContainerLowestDark = Color(0xFF0A0C10)
val surfaceContainerLowDark = Color(0xFF14171D)
val surfaceContainerDark = Brand.Steel
val surfaceContainerHighDark = Color(0xFF1F242C)
val surfaceContainerHighestDark = Color(0xFF262B34)

// ---- Material 3: tema claro ----
val primaryLight = Color(0xFFD42F22) // coral mais escuro para texto passar de 4,5:1 no branco
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFFFE1DD)
val onPrimaryContainerLight = Color(0xFF5C120C)
val secondaryLight = Color(0xFF4D7C0F)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFE4F7B0)
val onSecondaryContainerLight = Color(0xFF1F3300)
val tertiaryLight = Color(0xFF1D6FD1)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFD8E8FB)
val onTertiaryContainerLight = Color(0xFF0B2A52)
val errorLight = Color(0xFFB3261E)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFF9DEDC)
val onErrorContainerLight = Color(0xFF410E0B)
val backgroundLight = Brand.Ice
val onBackgroundLight = Brand.Ink
val surfaceLight = Brand.Ice
val onSurfaceLight = Brand.Ink
val surfaceVariantLight = Color(0xFFEBEEF2)
val onSurfaceVariantLight = Color(0xFF5A6270)
val outlineLight = Color(0xFF8A919C)
val outlineVariantLight = Color(0xFFDCE1E7)
val scrimLight = Color(0xFF000000)
val inverseSurfaceLight = Brand.Steel
val inverseOnSurfaceLight = Brand.Ice
val inversePrimaryLight = Color(0xFFFF7A6E)
val surfaceDimLight = Color(0xFFDCE1E7)
val surfaceBrightLight = Color(0xFFFFFFFF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFFFFFFF)
val surfaceContainerLight = Color(0xFFFFFFFF)
val surfaceContainerHighLight = Color(0xFFEEF1F4)
val surfaceContainerHighestLight = Color(0xFFE6EAEF)

// ---- Sinal do GPS / sensores ----
val signalStrongLight = Color(0xFF4D7C0F)
val signalStrongDark = Brand.Lime
val signalModerateLight = Color(0xFFB26A00)
val signalModerateDark = Color(0xFFFFB547)
val signalWeakLight = errorLight
val signalWeakDark = errorDark
val signalNoneLight = Color(0xFF8A919C)
val signalNoneDark = Color(0xFF6F7785)
