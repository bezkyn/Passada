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
package de.tadris.fitness.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import de.tadris.fitness.Instance
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutTypeManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

@Serializable
private data class HealthState(
    val enabled: Boolean = false,
    val syncedWorkouts: Set<Long> = emptySet(),
    /** Início da última janela de passos já enviada. */
    val lastStepWindow: Long = 0,
)

/**
 * Envia atividades (sessão, distância, calorias) e passos para o Health Connect do Android.
 * Tudo fica no aparelho: o Health Connect é local. Cada registro leva um clientRecordId
 * "stride-…", então reenviar não duplica.
 */
object HealthSync {

    private const val STEP_WINDOW_MS = 15 * 60 * 1000L
    private val json = Json { ignoreUnknownKeys = true }
    private val running = AtomicBoolean(false)

    val PERMISSIONS = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
    )

    private fun file(context: Context) = File(context.filesDir, "stride_health.json")

    private fun state(context: Context): HealthState = runCatching {
        val f = file(context)
        if (f.exists()) json.decodeFromString(HealthState.serializer(), f.readText()) else HealthState()
    }.getOrDefault(HealthState())

    private fun save(context: Context, s: HealthState) {
        runCatching { file(context).writeText(json.encodeToString(HealthState.serializer(), s)) }
    }

    fun isAvailable(context: Context) =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    fun needsInstall(context: Context) =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    fun isEnabled(context: Context) = state(context).enabled

    fun setEnabled(context: Context, enabled: Boolean) = save(context, state(context).copy(enabled = enabled))

    suspend fun hasPermissions(context: Context): Boolean = runCatching {
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(PERMISSIONS)
    }.getOrDefault(false)

    /** Sincroniza se o usuário ligou o envio e deu as permissões. Devolve quantos registros foram enviados. */
    suspend fun syncIfEnabled(context: Context): Int {
        if (!isEnabled(context) || !isAvailable(context)) return 0
        return sync(context)
    }

    suspend fun sync(context: Context): Int {
        if (!running.compareAndSet(false, true)) return 0
        try {
            if (!hasPermissions(context)) return 0
            val client = HealthConnectClient.getOrCreate(context)
            val instance = Instance.getInstance(context)
            var st = state(context)
            var sent = 0
            val device = Device(type = Device.TYPE_PHONE)

            // Atividades
            val workouts = instance.db.workoutDao().getWorkouts().filter { it.end > 0 && it.id !in st.syncedWorkouts }
            for (w in workouts) {
                runCatching { client.insertRecords(recordsFor(w, device)) }.onSuccess {
                    sent++
                    st = st.copy(syncedWorkouts = st.syncedWorkouts + w.id)
                }
            }

            // Passos: janelas de 15 min já fechadas
            val now = System.currentTimeMillis()
            val from = maxOf(st.lastStepWindow + 1, now - 30L * 24 * 60 * 60 * 1000)
            val samples = instance.db.stepDao().getStepsInRange(from, now - STEP_WINDOW_MS).filter { it.steps > 0 }
            if (samples.isNotEmpty()) {
                val records = samples.map { s ->
                    val start = Instant.ofEpochMilli(s.windowStart)
                    val end = Instant.ofEpochMilli(s.windowStart + STEP_WINDOW_MS)
                    StepsRecord(
                        startTime = start, startZoneOffset = offset(start),
                        endTime = end, endZoneOffset = offset(end),
                        count = s.steps.toLong(),
                        metadata = Metadata.autoRecorded(device = device, clientRecordId = "stride-steps-${s.windowStart}"),
                    )
                }
                records.chunked(500).forEach { client.insertRecords(it) }
                sent += records.size
                st = st.copy(lastStepWindow = samples.maxOf { it.windowStart })
            }
            save(context, st)
            return sent
        } catch (e: Exception) {
            return 0
        } finally {
            running.set(false)
        }
    }

    private fun offset(t: Instant) = ZoneId.systemDefault().rules.getOffset(t)

    private fun recordsFor(w: Workout, device: Device): List<Record> {
        val start = Instant.ofEpochMilli(w.start)
        val end = Instant.ofEpochMilli(maxOf(w.end, w.start + 1000))
        val id = "stride-workout-${w.uuid}"
        val title = w.comment?.lineSequence()?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        val out = mutableListOf<Record>(
            ExerciseSessionRecord(
                startTime = start, startZoneOffset = offset(start),
                endTime = end, endZoneOffset = offset(end),
                exerciseType = exerciseType(w.workoutTypeId),
                title = title,
                metadata = Metadata.activelyRecorded(device = device, clientRecordId = id),
            )
        )
        if (w.distance > 0) out += DistanceRecord(
            startTime = start, startZoneOffset = offset(start),
            endTime = end, endZoneOffset = offset(end),
            distance = Length.meters(w.distance),
            metadata = Metadata.activelyRecorded(device = device, clientRecordId = "$id-distance"),
        )
        if (w.kcal > 0) out += ActiveCaloriesBurnedRecord(
            startTime = start, startZoneOffset = offset(start),
            endTime = end, endZoneOffset = offset(end),
            energy = Energy.kilocalories(w.kcal),
            metadata = Metadata.activelyRecorded(device = device, clientRecordId = "$id-energy"),
        )
        return out
    }

    private fun exerciseType(typeId: String): Int = when (typeId) {
        WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
        WorkoutTypeManager.WORKOUT_TYPE_ID_TREADMILL -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
        WorkoutTypeManager.WORKOUT_TYPE_ID_WALKING -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
        WorkoutTypeManager.WORKOUT_TYPE_ID_HIKING -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
        WorkoutTypeManager.WORKOUT_TYPE_ID_CYCLING -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
        WorkoutTypeManager.WORKOUT_TYPE_ID_SWIMMING -> ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER
        WorkoutTypeManager.WORKOUT_TYPE_ID_ROWING -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING
        WorkoutTypeManager.WORKOUT_TYPE_ID_INLINE_SKATING, WorkoutTypeManager.WORKOUT_TYPE_ID_SKATEBOARDING -> ExerciseSessionRecord.EXERCISE_TYPE_SKATING
        WorkoutTypeManager.WORKOUT_TYPE_ID_PUSH_UPS, WorkoutTypeManager.WORKOUT_TYPE_ID_PULL_UPS -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
        else -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
    }
}
