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
package de.tadris.fitness.ui.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import de.tadris.fitness.Instance
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Foto de perfil: um JPEG quadrado de 512 px em filesDir. Nunca sai do aparelho. */
object ProfilePhoto {

    private const val SIZE = 512

    /** Muda a cada foto salva ou apagada, para as telas recarregarem. */
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version

    fun file(context: Context) = File(context.filesDir, "profile_photo.jpg")

    fun exists(context: Context) = file(context).exists()

    /** Lê a imagem escolhida, corta o centro em quadrado, reduz e salva. */
    suspend fun save(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val src = decode(context, uri) ?: return@runCatching false
            val side = minOf(src.width, src.height)
            val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
            val scaled = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
            FileOutputStream(file(context)).use { scaled.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            _version.value = System.currentTimeMillis()
            true
        }.getOrDefault(false)
    }

    fun delete(context: Context) {
        file(context).delete()
        _version.value = System.currentTimeMillis()
    }

    fun load(context: Context): ImageBitmap? {
        val f = file(context)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            return android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val f = maxOf(info.size.width, info.size.height).toFloat() / 1600
                if (f > 1f) decoder.setTargetSize((info.size.width / f).toInt(), (info.size.height / f).toInt())
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}

/** Avatar: a foto de perfil ou, sem foto, a inicial do nome sobre o aço. */
@Composable
fun ProfileAvatar(size: Dp, shape: Shape, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version by ProfilePhoto.version.collectAsState()
    val photo by produceState<ImageBitmap?>(null, version) {
        value = withContext(Dispatchers.IO) { ProfilePhoto.load(context) }
    }
    val pc = PassadaTheme.colors
    Box(modifier.size(size).clip(shape).background(pc.s2), contentAlignment = Alignment.Center) {
        val p = photo
        if (p != null) {
            Image(p, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val name = Instance.getInstance(context).userPreferences.profileName.trim()
            Text(
                name.take(1).uppercase().ifEmpty { "S" },
                style = PassadaType.title1.copy(fontSize = (size.value * 0.45f).sp),
                color = pc.ink,
            )
        }
    }
}
