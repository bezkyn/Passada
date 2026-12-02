/*
 * Copyright (c) 2026 Stride
 *
 * This file is part of Stride.
 *
 * Stride is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Stride is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package de.tadris.fitness.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType

/**
 * Barra de topo no estilo Stride com a mesma assinatura do TopAppBar do Material 3, para as
 * telas antigas trocarem só o import. Segue as cores do tema ativo (vidro, escuro, claro, OLED).
 * Com `colors` (barra sobre mapa ou conteúdo) o fundo fica escuro e semiopaco; `scrollBehavior` é ignorado.
 */
private val NoNavigation: @Composable () -> Unit = {}

@Composable
fun StrideTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = NoNavigation,
    actions: @Composable RowScope.() -> Unit = {},
    colors: Any? = null,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: Any? = null,
) {
    val pc = PassadaTheme.colors
    CompositionLocalProvider(LocalContentColor provides pc.ink) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(if (colors != null) pc.solid.copy(alpha = 0.85f) else pc.bg)
                .statusBarsPadding()
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Ícone de voltar dentro do quadrado da marca (fica vazio quando a tela não tem um)
            if (navigationIcon !== NoNavigation) {
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.size(40.dp).clip(shape).background(pc.s1).border(BorderStroke(1.dp, pc.line), shape),
                    contentAlignment = Alignment.Center,
                ) { navigationIcon() }
            }
            Box(Modifier.weight(1f)) {
                ProvideTextStyle(
                    PassadaType.title2.copy(fontSize = PassadaType.title2.fontSize * 1.2f, color = pc.ink)
                ) { title() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}
