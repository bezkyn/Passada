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
package de.tadris.fitness.routes

import android.content.Context
import de.tadris.fitness.Instance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.mapsforge.core.model.LatLong
import java.io.File

/** Rota favorita: aponta para uma atividade gravada (a rota são as amostras de GPS dela). */
@Serializable
data class FavoriteRoute(val workoutId: Long, val name: String, val addedAt: Long = System.currentTimeMillis())

@Serializable
private data class RoutesFile(
    val routes: List<FavoriteRoute> = emptyList(),
    /** Rota mostrada no mapa durante a gravação (0 = nenhuma). */
    val following: Long = 0,
)

/** Rotas favoritas em arquivo (filesDir/stride_routes.json). */
object FavoriteRoutes {

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version
    private var cache: RoutesFile? = null

    private fun file(context: Context) = File(context.filesDir, "stride_routes.json")

    private fun data(context: Context): RoutesFile = synchronized(lock) {
        cache ?: runCatching {
            val f = file(context)
            if (f.exists()) json.decodeFromString(RoutesFile.serializer(), f.readText()) else RoutesFile()
        }.getOrDefault(RoutesFile()).also { cache = it }
    }

    private fun write(context: Context, d: RoutesFile) = synchronized(lock) {
        cache = d
        runCatching { file(context).writeText(json.encodeToString(RoutesFile.serializer(), d)) }
        _version.value = System.currentTimeMillis()
    }

    /** Relê do disco na próxima leitura (usado depois de restaurar um backup). */
    fun invalidate() = synchronized(lock) {
        cache = null
        _version.value = System.currentTimeMillis()
    }

    fun all(context: Context) = data(context).routes.sortedByDescending { it.addedAt }

    fun isFavorite(context: Context, workoutId: Long) = data(context).routes.any { it.workoutId == workoutId }

    fun add(context: Context, workoutId: Long, name: String) {
        val d = data(context)
        if (d.routes.none { it.workoutId == workoutId }) write(context, d.copy(routes = d.routes + FavoriteRoute(workoutId, name)))
    }

    fun remove(context: Context, workoutId: Long) {
        val d = data(context)
        write(context, d.copy(routes = d.routes.filter { it.workoutId != workoutId }, following = if (d.following == workoutId) 0 else d.following))
    }

    fun following(context: Context): Long = data(context).following

    fun follow(context: Context, workoutId: Long) {
        write(context, data(context).copy(following = workoutId))
    }

    /** Pontos da rota seguida, para desenhar no mapa da gravação (chamar fora da thread principal). */
    fun followingPoints(context: Context): List<LatLong> {
        val id = following(context).takeIf { it != 0L } ?: return emptyList()
        return runCatching {
            Instance.getInstance(context).db.workoutDao().getAllSamplesOfWorkout(id).map { it.toLatLong() }
        }.getOrDefault(emptyList())
    }
}
