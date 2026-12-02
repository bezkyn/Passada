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
package de.tadris.fitness.data.backup

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

/**
 * Perfil, preferências e arquivos dos recursos do Stride dentro do backup (auditoria BKP-01).
 * Os dados ficam no ZIP como `prefs.json` e `files/<nome>`.
 */
object AppStateBackup {

    const val PREFS_ENTRY = "prefs.json"
    const val FILES_PREFIX = "files/"

    /** Arquivos de filesDir que entram no backup. Cache e log ficam de fora. */
    val FILES = listOf("stride_shoes.json", "stride_routes.json", "profile_photo.jpg")

    /** Valor serializável com o tipo, para restaurar com o setter certo. */
    data class PrefValue(val t: String = "", val v: Any? = null)

    fun exportPreferences(context: Context): Map<String, PrefValue> =
        PreferenceManager.getDefaultSharedPreferences(context).all.mapNotNull { (key, value) ->
            val typed = when (value) {
                is Boolean -> PrefValue("b", value)
                is Int -> PrefValue("i", value)
                is Long -> PrefValue("l", value)
                is Float -> PrefValue("f", value.toDouble())
                is String -> PrefValue("s", value)
                is Set<*> -> PrefValue("ss", value.filterIsInstance<String>().toList())
                else -> null
            }
            typed?.let { key to it }
        }.toMap()

    /**
     * @param replace true = substitui; false (mesclar) = só preenche o que ainda não existe
     */
    fun importPreferences(context: Context, values: Map<String, PrefValue>, replace: Boolean) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val editor = prefs.edit()
        for ((key, pv) in values) {
            if (!replace && prefs.contains(key)) continue
            put(editor, key, pv)
        }
        editor.commit()
    }

    private fun put(editor: SharedPreferences.Editor, key: String, pv: PrefValue) {
        val v = pv.v ?: return
        when (pv.t) {
            "b" -> (v as? Boolean)?.let { editor.putBoolean(key, it) }
            "i" -> (v as? Number)?.let { editor.putInt(key, it.toInt()) }
            "l" -> (v as? Number)?.let { editor.putLong(key, it.toLong()) }
            "f" -> (v as? Number)?.let { editor.putFloat(key, it.toFloat()) }
            "s" -> (v as? String)?.let { editor.putString(key, it) }
            "ss" -> (v as? List<*>)?.let { list -> editor.putStringSet(key, list.filterIsInstance<String>().toSet()) }
        }
    }

    /** Depois de restaurar arquivos, os repositórios em memória precisam reler do disco. */
    fun reloadStores() {
        de.tadris.fitness.gear.ShoeStore.invalidate()
        de.tadris.fitness.routes.FavoriteRoutes.invalidate()
    }
}
