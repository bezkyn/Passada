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
package de.tadris.fitness.ui.routes

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Workout
import de.tadris.fitness.routes.FavoriteRoutes
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaLabel
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.passada.RouteThumbnail
import de.tadris.fitness.ui.passada.workoutTitle
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Rotas favoritas: escolha uma para aparecer em lima no mapa da próxima gravação. */
@Composable
fun FavoriteRoutesScreen(onBack: () -> Unit, onOpenWorkout: (Long) -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val version by FavoriteRoutes.version.collectAsState()
    val routes = remember(version) { FavoriteRoutes.all(context) }
    val following = remember(version) { FavoriteRoutes.following(context) }
    val workouts by produceState<Map<Long, Workout>>(emptyMap(), version) {
        value = withContext(Dispatchers.IO) {
            val dao = Instance.getInstance(context).db.workoutDao()
            routes.mapNotNull { r -> dao.getWorkoutById(r.workoutId)?.let { r.workoutId to it } }.toMap()
        }
    }
    val units = Instance.getInstance(context).distanceUnitUtils

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.routes_title), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(if (routes.isEmpty()) R.string.routes_empty else R.string.routes_intro), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            routes.forEach { r ->
                val w = workouts[r.workoutId]
                val isFollowing = following == r.workoutId
                PassadaCard(Modifier.fillMaxWidth(), onClick = { onOpenWorkout(r.workoutId) }) {
                    RouteThumbnail(workoutId = r.workoutId, height = 110.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, style = MaterialTheme.typography.titleMedium, color = pc.ink)
                            if (w != null) Text(units.getDistance(w.distance.toInt()), style = PassadaType.numberM, color = pc.muted)
                        }
                        if (isFollowing) PassadaTag(stringResource(R.string.routes_following))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallButton(
                            stringResource(if (isFollowing) R.string.routes_stop else R.string.routes_follow),
                            filled = !isFollowing, modifier = Modifier.weight(1f),
                        ) {
                            FavoriteRoutes.follow(context, if (isFollowing) 0 else r.workoutId)
                            if (!isFollowing) Toast.makeText(context, R.string.routes_follow_hint, Toast.LENGTH_LONG).show()
                        }
                        SmallButton(stringResource(R.string.routes_remove), filled = false, modifier = Modifier.weight(1f)) {
                            FavoriteRoutes.remove(context, r.workoutId)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SmallButton(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Text(
        text, style = MaterialTheme.typography.labelLarge, color = if (filled) Color.White else pc.ink,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier.clip(shape).background(if (filled) pc.coral else pc.s2).border(1.dp, if (filled) pc.coral else pc.line, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
    )
}

/** No detalhe da atividade: estrela para salvar a rota como favorita. */
@Composable
fun FavoriteRouteRow(workout: Workout, hasRoute: Boolean) {
    if (!hasRoute) return
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val version by FavoriteRoutes.version.collectAsState()
    val fav = remember(version, workout.id) { FavoriteRoutes.isFavorite(context, workout.id) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pc.s1).border(1.dp, pc.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) {
                if (fav) FavoriteRoutes.remove(context, workout.id)
                else {
                    FavoriteRoutes.add(context, workout.id, workoutTitle(context, workout))
                    Toast.makeText(context, R.string.routes_added, Toast.LENGTH_SHORT).show()
                }
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(R.drawable.ph_path), null, tint = if (fav) pc.limeText else pc.muted, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            PassadaLabel(stringResource(R.string.routes_title))
            Text(stringResource(if (fav) R.string.routes_is_favorite else R.string.routes_save), style = MaterialTheme.typography.bodyLarge, color = pc.ink)
        }
        if (fav) PassadaTag(stringResource(R.string.routes_saved))
    }
}

