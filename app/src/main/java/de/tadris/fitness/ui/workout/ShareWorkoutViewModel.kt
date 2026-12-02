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

package de.tadris.fitness.ui.workout

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import de.tadris.fitness.data.WorkoutCapability
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutData
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.stats.aggregation.WorkoutInformation
import de.tadris.fitness.stats.aggregation.WorkoutInformationManager
import de.tadris.fitness.stats.aggregation.information.Hidden
import de.tadris.fitness.util.DataManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** Fundo da imagem compartilhada: mapa, foto ou um dos fundos desenhados (com só o traço do percurso). */
enum class ShareBackground { MAP, PHOTO, DESIGN }

/** Onde ficam os números: na faixa de baixo ou grandes, no meio da imagem. */
enum class ShareLayout { BOTTOM, CENTER }

data class ShareMetricSlot(val label: String, val value: String)

data class ShareWorkoutFormState(
    val workout: Workout,
    val data: WorkoutData,
    val workoutType: WorkoutType,
    val slots: List<ShareMetricSlot>,
    val availableInfo: List<WorkoutInformation>,
)

sealed interface ShareWorkoutUiState {
    data object Loading : ShareWorkoutUiState
    data class Ready(val form: ShareWorkoutFormState) : ShareWorkoutUiState
    data class Error(val message: String) : ShareWorkoutUiState
}

class ShareWorkoutViewModel(
    application: Application,
    private val workoutId: Long,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ShareWorkoutUiState>(ShareWorkoutUiState.Loading)
    val uiState: StateFlow<ShareWorkoutUiState> = _uiState

    private val _background = MutableStateFlow(ShareBackground.MAP)
    val background: StateFlow<ShareBackground> = _background

    private val _photo = MutableStateFlow<Bitmap?>(null)
    val photo: StateFlow<Bitmap?> = _photo

    private val _design = MutableStateFlow(ShareDesign.PULSO)
    val design: StateFlow<ShareDesign> = _design

    private val _layout = MutableStateFlow(ShareLayout.BOTTOM)
    val layout: StateFlow<ShareLayout> = _layout

    fun selectDesign(d: ShareDesign) {
        _design.value = d
        _background.value = ShareBackground.DESIGN
    }

    fun setLayout(l: ShareLayout) {
        _layout.value = l
    }

    private var pendingCameraUri: android.net.Uri? = null

    fun setBackground(bg: ShareBackground) {
        _background.value = if (bg == ShareBackground.PHOTO && _photo.value == null) _background.value else bg
    }

    /** Arquivo temporário para a câmera gravar a foto. */
    fun newCameraUri(context: Context): android.net.Uri {
        val ts = System.currentTimeMillis()
        val file = DataManager.createSharableFile(context, "passada-foto_$ts.jpg")
        return DataManager.provide(context, file).also { pendingCameraUri = it }
    }

    fun onCameraResult(context: Context, success: Boolean) {
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) loadPhoto(context, uri)
    }

    /** Lê a foto escolhida (galeria ou câmera), já virada do jeito certo e reduzida. */
    fun loadPhoto(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { runCatching { decode(context, uri) }.getOrNull() }
            if (bmp != null) {
                _photo.value = bmp
                _background.value = ShareBackground.PHOTO
            }
        }
    }

    private fun decode(context: Context, uri: android.net.Uri): Bitmap? {
        val maxSide = 2048
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            return android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val f = maxOf(w, h).toFloat() / maxSide
                if (f > 1f) decoder.setTargetSize((w / f).toInt(), (h / f).toInt())
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
    }

    private val informationManager by lazy {
        WorkoutInformationManager(getApplication()).also { it.addInformation(Hidden(getApplication())) }
    }

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.value = withContext(Dispatchers.IO) {
                try {
                    val instance = Instance.getInstance(getApplication())
                    val dao = instance.db.workoutDao()
                    val workout = dao.getWorkoutById(workoutId)
                        ?: return@withContext ShareWorkoutUiState.Error("Workout not found")
                    val data = WorkoutData.fromWorkout(dao, workout)
                    val workoutType = workout.getWorkoutType(getApplication())
                    ShareWorkoutUiState.Ready(
                        ShareWorkoutFormState(
                            workout = workout,
                            data = data,
                            workoutType = workoutType,
                            slots = buildShareMetrics(workout, data),
                            availableInfo = informationManager.getAvailableInformationFor(workout),
                        )
                    )
                } catch (e: Exception) {
                    ShareWorkoutUiState.Error(e.message ?: getApplication<android.app.Application>().getString(de.tadris.fitness.R.string.unknown_error))
                }
            }
        }
    }

    /**
     * As 6 métricas da imagem, as mesmas do detalhe: distância, duração, ritmo, calorias,
     * passos (contados pelo pedômetro ou estimados) e subida. As que não se aplicam ficam de fora.
     */
    private fun buildShareMetrics(workout: Workout, data: WorkoutData): List<ShareMetricSlot> {
        val app = getApplication<Application>()
        val instance = Instance.getInstance(app)
        val units = instance.distanceUnitUtils
        val out = mutableListOf<ShareMetricSlot>()
        val hasDistance = workout.distance > 0
        if (hasDistance) out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.share_m_distance), units.getDistance(workout.distance.toInt()))
        else if (workout.repetitions > 0) out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.workoutRepetitions), workout.repetitions.toString())
        out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.share_m_duration), units.getHourMinuteSecondTime(workout.activeDuration))
        if (hasDistance) out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.share_m_pace), units.getPace(workout.averagePaceActive))
        out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.share_m_kcal), instance.energyUnitUtils.getEnergy(workout.energy))
        val counted = runCatching { instance.db.stepDao().getStepsBetween(workout.start, workout.end) }.getOrDefault(0)
        val stepLen = instance.userPreferences.measurements.stepLength.toDouble()
        val steps = if (counted > 0) counted else if (hasDistance && stepLen > 0.2) (workout.distance / stepLen).toInt() else 0
        if (steps > 0) {
            val label = app.getString(if (counted > 0) de.tadris.fitness.R.string.share_m_steps else de.tadris.fitness.R.string.share_m_steps_estimated)
            out += ShareMetricSlot(label, java.text.NumberFormat.getIntegerInstance().format(steps))
        }
        if (data.samples.size >= 2) {
            val ascent = runCatching { de.tadris.fitness.data.CalculatedValues(data).ascent }.getOrDefault(0.0)
            if (!ascent.isNaN() && ascent >= 1) out += ShareMetricSlot(app.getString(de.tadris.fitness.R.string.share_m_ascent), units.getElevation(Math.round(ascent).toInt()))
        }
        return out
    }

    @Suppress("unused")
    private fun buildSlots(workout: Workout): List<ShareMetricSlot> {
        val prefs = Instance.getInstance(getApplication())
            .userPreferences.sharingScreenInformationPreferences
        return (0..2).map { slot ->
            val id = prefs.getIdOfDisplayedInformation(WorkoutCapability.GPS.id, slot)
            val info = informationManager.findById(id) ?: Hidden(getApplication())
            if (info is Hidden) {
                ShareMetricSlot("", "")
            } else {
                ShareMetricSlot(
                    label = getApplication<Application>().getString(info.titleRes),
                    value = info.getFormattedValueFromWorkout(workout),
                )
            }
        }
    }

    fun selectMetric(slot: Int, informationTypeId: String) {
        val current = _uiState.value as? ShareWorkoutUiState.Ready ?: return
        Instance.getInstance(getApplication()).userPreferences.sharingScreenInformationPreferences
            .setIdOfDisplayedInformation(WorkoutCapability.GPS.id, slot, informationTypeId)
        _uiState.value = current.copy(
            form = current.form.copy(slots = buildShareMetrics(current.form.workout, current.form.data))
        )
    }

    /** Salva o PNG (com transparência) em Imagens/Passada. No Android 9 ou antes, abre o compartilhar. */
    fun saveBitmap(bitmap: Bitmap, context: Context) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return@runCatching false
                    val ts = System.currentTimeMillis()
                    val values = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "passada_$ts.png")
                        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/Passada")
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                    resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return@runCatching false
                    true
                }.getOrDefault(false)
            }
            if (ok) android.widget.Toast.makeText(context, de.tadris.fitness.R.string.sticker_saved, android.widget.Toast.LENGTH_SHORT).show()
            else shareBitmap(bitmap, context)
        }
    }

    fun shareBitmap(bitmap: Bitmap, context: Context) {
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    val ts = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis()).toString()
                    val file = DataManager.createSharableFile(context, "passada-atividade_$ts.png")
                    FileOutputStream(file).use {
                        bitmap.compress(
                            Bitmap.CompressFormat.PNG,
                            100,
                            it
                        )
                    }
                    DataManager.provide(context, file)
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    setDataAndType(uri, "image/png")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra(Intent.EXTRA_STREAM, uri)
                }
                context.startActivity(Intent.createChooser(intent, null))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
