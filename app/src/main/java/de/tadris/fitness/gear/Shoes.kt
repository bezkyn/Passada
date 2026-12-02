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
package de.tadris.fitness.gear

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutTypeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Um par de tênis: quanto já rodou antes do app, limite de troca e para quais atividades é o padrão. */
@Serializable
data class Shoe(
    val id: Long,
    val name: String,
    val limitKm: Int = 700,
    val startKm: Double = 0.0,
    val defaultFor: Set<String> = emptySet(),
    val createdAt: Long = System.currentTimeMillis(),
    val retired: Boolean = false,
)

@Serializable
private data class ShoeFile(
    val shoes: List<Shoe> = emptyList(),
    /** workoutId -> shoeId (0 = nenhum tênis). Sobrepõe a escolha automática. */
    val assignments: Map<Long, Long> = emptyMap(),
)

/** Tênis com a distância somada. */
data class ShoeStats(val shoe: Shoe, val km: Double, val workouts: Int) {
    val fraction get() = if (shoe.limitKm > 0) (km / shoe.limitKm).toFloat() else 0f
    val nearLimit get() = !shoe.retired && fraction >= 0.9f
}

/** Tênis guardados em arquivo (filesDir/stride_shoes.json). Nada sai do aparelho. */
object ShoeStore {

    /** Tipos em que tênis fazem sentido. */
    val FOOT_TYPES = listOf(
        WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING,
        WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val _state = MutableStateFlow<ShoeFile?>(null)
    private val lock = Any()

    private fun file(context: Context) = File(context.filesDir, "stride_shoes.json")

    private fun data(context: Context): ShoeFile = synchronized(lock) {
        _state.value ?: runCatching {
            val f = file(context)
            if (f.exists()) json.decodeFromString(ShoeFile.serializer(), f.readText()) else ShoeFile()
        }.getOrDefault(ShoeFile()).also { _state.value = it }
    }

    private fun write(context: Context, d: ShoeFile) = synchronized(lock) {
        _state.value = d
        runCatching { file(context).writeText(json.encodeToString(ShoeFile.serializer(), d)) }
    }

    /** Relê do disco na próxima leitura (usado depois de restaurar um backup). */
    fun invalidate() = synchronized(lock) { _state.value = null }

    fun flow(context: Context): StateFlow<Any?> {
        data(context)
        @Suppress("UNCHECKED_CAST")
        return _state as StateFlow<Any?>
    }

    fun shoes(context: Context) = data(context).shoes

    fun save(context: Context, shoe: Shoe) {
        val d = data(context)
        // só um padrão por tipo de atividade
        val others = d.shoes.filter { it.id != shoe.id }.map { it.copy(defaultFor = it.defaultFor - shoe.defaultFor) }
        write(context, d.copy(shoes = (others + shoe).sortedBy { it.createdAt }))
    }

    fun delete(context: Context, id: Long) {
        val d = data(context)
        write(context, d.copy(shoes = d.shoes.filter { it.id != id }, assignments = d.assignments.filterValues { it != id }))
    }

    fun assign(context: Context, workoutId: Long, shoeId: Long) {
        val d = data(context)
        write(context, d.copy(assignments = d.assignments + (workoutId to shoeId)))
    }

    /** Tênis da atividade: o escolhido à mão ou, sem escolha, o padrão do tipo (para atividades depois do cadastro). */
    fun shoeFor(context: Context, workout: Workout): Shoe? = shoeFor(data(context), workout)

    private fun shoeFor(d: ShoeFile, workout: Workout): Shoe? {
        d.assignments[workout.id]?.let { id -> return d.shoes.firstOrNull { it.id == id } }
        if (workout.workoutTypeId !in FOOT_TYPES) return null
        return d.shoes.firstOrNull { !it.retired && workout.workoutTypeId in it.defaultFor && workout.start >= it.createdAt }
    }

    fun stats(context: Context, workouts: List<Workout>): List<ShoeStats> {
        val d = data(context)
        val byShoe = workouts.filter { it.end > 0 }.groupBy { shoeFor(d, it)?.id }
        return d.shoes.map { s ->
            val list = byShoe[s.id].orEmpty()
            ShoeStats(s, s.startKm + list.sumOf { it.distance } / 1000.0, list.size)
        }.sortedWith(compareBy<ShoeStats> { it.shoe.retired }.thenByDescending { it.km })
    }
}

class ShoesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = Instance.getInstance(app).db.workoutDao()

    val stats: StateFlow<List<ShoeStats>> = combine(dao.getWorkoutsFlow(), ShoeStore.flow(app)) { workouts, _ ->
        ShoeStore.stats(app, workouts)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
