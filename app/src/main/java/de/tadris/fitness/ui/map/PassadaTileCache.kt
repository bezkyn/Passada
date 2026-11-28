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

package de.tadris.fitness.ui.map

import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import org.mapsforge.core.graphics.TileBitmap
import org.mapsforge.map.android.graphics.AndroidGraphicFactory
import org.mapsforge.map.layer.cache.TileCache
import org.mapsforge.map.layer.queue.Job

/**
 * Estilo de mapa do Passada (proposta, página 21): tons neutros, quase sem cor,
 * para a rota coral ser sempre o elemento mais forte.
 * Escuro: inverte o brilho mantendo os matizes e tira quase toda a saturação.
 * Claro: só tira boa parte da saturação e clareia levemente.
 */
class PassadaTileCache(private val delegate: TileCache, dark: Boolean) : TileCache by delegate {

    private val paint = Paint().apply {
        val m = ColorMatrix()
        if (dark) {
            m.set(
                floatArrayOf(
                    0.574f, -1.430f, -0.144f, 0f, 255f,
                    -0.426f, -0.430f, -0.144f, 0f, 255f,
                    -0.426f, -1.430f, 0.856f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            m.postConcat(ColorMatrix().apply { setSaturation(0.18f) })
            // escurece um pouco e puxa para o azul-acinzentado da marca (#151920)
            m.postConcat(ColorMatrix(floatArrayOf(
                0.78f, 0f, 0f, 0f, 6f,
                0f, 0.78f, 0f, 0f, 9f,
                0f, 0f, 0.80f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f,
            )))
        } else {
            m.setSaturation(0.30f)
            m.postConcat(ColorMatrix(floatArrayOf(
                0.92f, 0f, 0f, 0f, 16f,
                0f, 0.92f, 0f, 0f, 18f,
                0f, 0f, 0.92f, 0f, 20f,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        colorFilter = ColorMatrixColorFilter(m)
    }

    override fun put(key: Job?, bitmap: TileBitmap?) {
        delegate.put(key, bitmap?.let { styled(it) })
    }

    private fun styled(source: TileBitmap): TileBitmap {
        val result = AndroidGraphicFactory.INSTANCE.createTileBitmap(source.width, true)
        result.timestamp = source.timestamp
        Canvas(AndroidGraphicFactory.getBitmap(result)).drawBitmap(AndroidGraphicFactory.getBitmap(source), 0f, 0f, paint)
        return result
    }
}
