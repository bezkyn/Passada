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

import de.tadris.fitness.ui.theme.PhIcons

import android.app.Activity
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import de.tadris.fitness.ui.theme.PassadaType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import de.tadris.fitness.ui.theme.Brand
import de.tadris.fitness.ui.theme.PassadaTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.tadris.fitness.R
import de.tadris.fitness.stats.aggregation.WorkoutInformation
import de.tadris.fitness.ui.map.WorkoutMap
import de.tadris.fitness.ui.map.WorkoutMapColoring
import de.tadris.fitness.util.Icon as WorkoutIcon

private val gradientDark = Color(0xAF03031B)

@Composable
fun ShareWorkoutScreen(
    id: Long,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val vm: ShareWorkoutViewModel = viewModel(
        key = "share_workout_$id",
        factory = viewModelFactory {
            initializer {
                ShareWorkoutViewModel(context.applicationContext as Application, id)
            }
        }
    )
    val state by vm.uiState.collectAsState()

    when (val s = state) {
        is ShareWorkoutUiState.Loading -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator() }

        is ShareWorkoutUiState.Error -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { Text(s.message) }

        is ShareWorkoutUiState.Ready -> ShareWorkoutContent(state = s, vm = vm, onBack = onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareWorkoutContent(
    state: ShareWorkoutUiState.Ready,
    vm: ShareWorkoutViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as Activity
    val form = state.form

    var cardBoundsInWindow by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val background by vm.background.collectAsState()
    val design by vm.design.collectAsState()
    val layout by vm.layout.collectAsState()
    val photo by vm.photo.collectAsState()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.loadPhoto(context, uri)
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        vm.onCameraResult(context, ok)
    }

    // ---- Figurinhas (fundo transparente) ----
    var stickerMode by rememberSaveable { mutableStateOf(false) }
    var sticker by rememberSaveable { mutableStateOf<StickerKind?>(null) }
    val stickerData = remember(form) {
        StickerData(
            metrics = form.slots,
            samples = form.data.samples,
            splits = de.tadris.fitness.ui.workout.show.computeSplits(form.data.samples, pauses = form.data.pauses),
            start = form.workout.start,
            typeTitle = form.workoutType.title,
        )
    }
    val bgData = remember(form) {
        val units = de.tadris.fitness.Instance.getInstance(context).distanceUnitUtils
        val elev = runCatching { de.tadris.fitness.data.CalculatedValues(form.data).getRoundedElevationsMSL() }.getOrDefault(emptyList())
        ShareBgData(
            distance = if (form.workout.distance > 0) units.getDistance(form.workout.distance.toInt()) else "",
            elevations = elev,
            peak = elev.filter { !it.isNaN() }.maxOrNull()?.let { units.getElevation(Math.round(it).toInt()) } ?: "",
            splitPaces = stickerData.splits.filter { !it.partial }.map { it.paceMinPerKm },
        )
    }
    val stickerLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    fun exportSticker(save: Boolean) {
        scope.launch {
            val bmp = runCatching {
                stickerLayer.toImageBitmap().asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, false)
            }.getOrNull() ?: return@launch
            if (save) vm.saveBitmap(bmp, context) else vm.shareBitmap(bmp, context)
        }
    }

    fun captureAndShare() {
        if (stickerMode) {
            if (sticker != null) exportSticker(false)
            return
        }
        val rect = cardBoundsInWindow ?: return
        val bitmap = createBitmap(rect.width(), rect.height())
        PixelCopy.request(
            activity.window,
            rect,
            bitmap,
            { result -> if (result == PixelCopy.SUCCESS) vm.shareBitmap(bitmap, context) },
            Handler(Looper.getMainLooper()),
        )
    }

    val hasRoute = form.data.hasRouteData
    val currentPhoto = photo
    // sem rota não há mapa: cai no fundo desenhado
    val effective = when {
        background == ShareBackground.PHOTO && currentPhoto != null -> ShareBackground.PHOTO
        background == ShareBackground.MAP && hasRoute -> ShareBackground.MAP
        else -> ShareBackground.DESIGN
    }
    val coral = effective == ShareBackground.DESIGN && design.isLight
    val centered = layout == ShareLayout.CENTER

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.share).uppercase()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(PhIcons.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { captureAndShare() }) {
                        Icon(
                            PhIcons.Share,
                            contentDescription = stringResource(R.string.share)
                        )
                    }
                },
            )
        },
        bottomBar = {
          Column(Modifier.fillMaxWidth().background(PassadaTheme.colors.solid).navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LayoutOption(stringResource(R.string.share_mode_image), !stickerMode, Modifier.weight(1f)) { stickerMode = false }
                LayoutOption(stringResource(R.string.share_mode_stickers), stickerMode, Modifier.weight(1f)) { stickerMode = true }
            }
            if (!stickerMode) CompositionLocalProvider(LocalShareBgData provides bgData) { ShareOptionsBar(
                effective = effective,
                design = design,
                layout = layout,
                hasRoute = hasRoute,
                onMap = { vm.setBackground(ShareBackground.MAP) },
                onGallery = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onCamera = {
                    runCatching { vm.newCameraUri(context) }.getOrNull()?.let { uri ->
                        runCatching { takePhoto.launch(uri) }
                    }
                },
                onDesign = { vm.selectDesign(it) },
                onLayout = { vm.setLayout(it) },
            ) }
          }
        },
    ) { innerPadding ->
        if (stickerMode) {
            StickerPane(
                data = stickerData,
                selected = sticker,
                layer = stickerLayer,
                onSelect = { sticker = it },
                onSave = { exportSticker(true) },
                onShare = { exportSticker(false) },
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            return@Scaffold
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInWindow()
                    cardBoundsInWindow = android.graphics.Rect(
                        b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()
                    )
                },
        ) {
          // O cartão é desenhado numa medida de referência (360 × 640 dp) e escalado para a tela:
          // textos e números ficam proporcionais em qualquer aparelho e não saem cortados na imagem.
          BoxWithConstraints(Modifier.fillMaxSize()) {
            val k = minOf(maxWidth.value / 360f, maxHeight.value / 640f).coerceIn(0.6f, 1.6f)
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides androidx.compose.ui.unit.Density(baseDensity.density * k, 1f),
                LocalShareBgData provides bgData,
            ) {
            Box(Modifier.fillMaxSize()) {
            // ---- Fundo ----
            when (effective) {
                ShareBackground.PHOTO -> if (currentPhoto != null) Image(
                    bitmap = currentPhoto.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                ShareBackground.DESIGN -> ShareDesignBackground(design, Modifier.fillMaxSize())
                ShareBackground.MAP -> WorkoutMap(
                    data = form.data,
                    modifier = Modifier.fillMaxSize(),
                    coloring = WorkoutMapColoring.FollowPreference,
                    clickable = true,
                )
            }
            // escurece foto e mapa quando os números ficam no meio, para dar leitura
            if (centered && effective != ShareBackground.DESIGN) {
                Box(Modifier.fillMaxSize().background(Brand.Ink.copy(alpha = 0.38f)))
            }

            // ---- Percurso (só o traço, fora do mapa) ----
            if (hasRoute && effective != ShareBackground.MAP && !centered) {
                RouteDrawing(
                    form.data.samples, Modifier.fillMaxSize(),
                    lineColor = if (coral) Color.White else Brand.Coral,
                    outlineColor = if (coral) Brand.Ink else Color.White,
                )
            }

            // ---- Topo: ícone, marca e frase ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(if (coral) Color.Transparent else gradientDark, Color.Transparent)))
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val icon = form.workoutType.icon
                    if (icon != null && WorkoutIcon.getIcon(icon) != WorkoutIcon.OTHER.iconRes) {
                        Icon(
                            painter = painterResource(WorkoutIcon.getIcon(icon)),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(45.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        painter = painterResource(R.drawable.logo_small),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 35.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            shadow = Shadow(blurRadius = 10f),
                        ),
                        modifier = Modifier.padding(start = 8.dp, end = 12.dp),
                    )
                }
                if (effective == ShareBackground.DESIGN) {
                    Text(
                        text = stringResource(designTagline(design)).uppercase(),
                        style = PassadaType.title2,
                        color = if (coral) Brand.Ink else Brand.Lime,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp).shrinkToFit(),
                    )
                }
            }

            // ---- Números ----
            if (centered) {
                Column(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // as 3 principais grandes; as outras numa linha menor embaixo
                    form.slots.take(3).forEach { slot -> CenteredMetric(slot, dark = coral) }
                    val rest = form.slots.drop(3)
                    if (rest.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            rest.forEach { slot ->
                                MetricSlotItem(slot, dark = coral, centered = true, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (hasRoute && effective != ShareBackground.MAP) {
                        RouteDrawing(
                            form.data.samples, Modifier.size(150.dp),
                            lineColor = if (coral) Color.White else Brand.Coral,
                            outlineColor = if (coral) Brand.Ink else Color.White,
                            marginFraction = 0.08f,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, if (coral) Color.Transparent else gradientDark)))
                        .padding(horizontal = 5.dp, vertical = 8.dp),
                ) {
                    // grade de 3 colunas: distância, duração, ritmo / calorias, passos, subida
                    form.slots.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            row.forEach { slot ->
                                MetricSlotItem(slot = slot, dark = coral, modifier = Modifier.weight(1f))
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if (effective == ShareBackground.MAP) {
                Text(
                    text = stringResource(R.string.OpenStreetMapAttribution),
                    color = Color(0xFFDCDCDC),
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                )
            }
            }
            }
          }
        }
    }

}

/** Frase de incentivo de cada fundo desenhado. */
private fun designTagline(d: ShareDesign): Int = when (d) {
    ShareDesign.PULSO -> R.string.share_tag_pulso
    ShareDesign.PISTA -> R.string.share_tag_pista
    ShareDesign.TOPOGRAFIA -> R.string.share_tag_topografia
    ShareDesign.VELOCIDADE -> R.string.share_tag_velocidade
    ShareDesign.TRES_PASSADAS -> R.string.share_tag_tres
    ShareDesign.CORAL -> R.string.share_tag_coral
    ShareDesign.ASFALTO -> R.string.share_tag_asfalto
    ShareDesign.NASCER -> R.string.share_tag_nascer
    ShareDesign.QUILOMETRO -> R.string.share_tag_quilometro
    ShareDesign.ALTIMETRIA -> R.string.share_tag_altimetria
    ShareDesign.PARCIAIS -> R.string.share_tag_parciais
    ShareDesign.CHEGADA -> R.string.share_tag_chegada
    ShareDesign.RETICULA -> R.string.share_tag_reticula
    ShareDesign.LIMA -> R.string.share_tag_lima
    ShareDesign.NOTURNO -> R.string.share_tag_noturno
}

private fun designName(d: ShareDesign): Int = when (d) {
    ShareDesign.PULSO -> R.string.share_design_pulso
    ShareDesign.PISTA -> R.string.share_design_pista
    ShareDesign.TOPOGRAFIA -> R.string.share_design_topografia
    ShareDesign.VELOCIDADE -> R.string.share_design_velocidade
    ShareDesign.TRES_PASSADAS -> R.string.share_design_tres
    ShareDesign.CORAL -> R.string.share_design_coral
    ShareDesign.ASFALTO -> R.string.share_design_asfalto
    ShareDesign.NASCER -> R.string.share_design_nascer
    ShareDesign.QUILOMETRO -> R.string.share_design_quilometro
    ShareDesign.ALTIMETRIA -> R.string.share_design_altimetria
    ShareDesign.PARCIAIS -> R.string.share_design_parciais
    ShareDesign.CHEGADA -> R.string.share_design_chegada
    ShareDesign.RETICULA -> R.string.share_design_reticula
    ShareDesign.LIMA -> R.string.share_design_lima
    ShareDesign.NOTURNO -> R.string.share_design_noturno
}

/** Número grande no meio da imagem: rótulo pequeno em cima, valor em Barlow Condensed. */
@Composable
private fun CenteredMetric(slot: ShareMetricSlot, dark: Boolean) {
    if (slot.label.isEmpty()) return
    val color = if (dark) Brand.Ink else Color.White
    val shadow = if (dark) null else Shadow(color = Color.Black.copy(alpha = 0.45f), blurRadius = 12f)
    Column(
        modifier = Modifier.padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            slot.label.uppercase(),
            style = PassadaType.label.copy(fontSize = 13.sp, shadow = shadow),
            color = color.copy(alpha = 0.85f),
            maxLines = 1, softWrap = false,
            modifier = Modifier.shrinkToFit(),
        )
        de.tadris.fitness.ui.components.MetricNumber(
            value = slot.value,
            modifier = Modifier.shrinkToFit(),
            style = PassadaType.numberXL.copy(fontSize = 52.sp, lineHeight = 54.sp, shadow = shadow),
            color = color,
            unitColor = color.copy(alpha = 0.8f),
        )
    }
}

/** Barra de baixo: fundo (mapa, foto, câmera e os desenhados, com prévia) e posição dos números. */
@Composable
private fun ShareOptionsBar(
    effective: ShareBackground,
    design: ShareDesign,
    layout: ShareLayout,
    hasRoute: Boolean,
    onMap: () -> Unit,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onDesign: (ShareDesign) -> Unit,
    onLayout: (ShareLayout) -> Unit,
) {
    val pc = PassadaTheme.colors
    Column(
        Modifier.fillMaxWidth().background(pc.solid).padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hasRoute) IconOption(R.drawable.ph_map_trifold, stringResource(R.string.share_bg_map), effective == ShareBackground.MAP, onMap)
            IconOption(R.drawable.ph_image, stringResource(R.string.share_bg_gallery), effective == ShareBackground.PHOTO, onGallery)
            IconOption(R.drawable.ph_camera, stringResource(R.string.share_bg_camera), false, onCamera)
            ShareDesign.entries.forEach { d ->
                DesignOption(d, stringResource(designName(d)), effective == ShareBackground.DESIGN && design == d) { onDesign(d) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LayoutOption(stringResource(R.string.share_layout_bottom), layout == ShareLayout.BOTTOM, Modifier.weight(1f)) { onLayout(ShareLayout.BOTTOM) }
            LayoutOption(stringResource(R.string.share_layout_center), layout == ShareLayout.CENTER, Modifier.weight(1f)) { onLayout(ShareLayout.CENTER) }
        }
    }
}

private val OptionWidth = 64.dp
private val OptionHeight = 84.dp

@Composable
private fun IconOption(icon: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.size(OptionWidth, OptionHeight)
            .clip(shape)
            .background(if (selected) pc.coral else pc.s1)
            .border(2.dp, if (selected) pc.coral else pc.line, shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (selected) Color.White else pc.ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White else pc.ink, maxLines = 1)
    }
}

@Composable
private fun DesignOption(design: ShareDesign, label: String, selected: Boolean, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(OptionWidth, OptionHeight)
            .clip(shape)
            .border(2.dp, if (selected) pc.coral else pc.line, shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        ShareDesignThumb(design, Modifier.fillMaxSize())
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (design.isLight) Brand.Ink else Color.White,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
        )
    }
}

@Composable
private fun LayoutOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pc = PassadaTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color.White else pc.ink,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier
            .clip(shape)
            .background(if (selected) pc.coral else pc.s1)
            .border(1.dp, if (selected) pc.coral else pc.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

/** Grade de figurinhas; ao tocar numa, mostra grande com Salvar e Compartilhar. */
@Composable
private fun StickerPane(
    data: StickerData,
    selected: StickerKind?,
    layer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    onSelect: (StickerKind?) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pc = PassadaTheme.colors
    if (selected == null) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier.background(pc.solid),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(StickerKind.entries) { kind ->
                BoxWithConstraints(
                    Modifier.fillMaxWidth().aspectRatio(270f / 480f).clip(RoundedCornerShape(14.dp))
                        .checkerboard().border(1.dp, pc.line, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { onSelect(kind) },
                ) {
                    StickerContent(kind, data, k = maxWidth.value / 270f)
                }
            }
        }
        return
    }
    BackHandler { onSelect(null) }
    Column(modifier.background(pc.solid)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            val k = minOf(maxWidth.value / 270f, maxHeight.value / 480f)
            Box(Modifier.clip(RoundedCornerShape(14.dp)).checkerboard()) {
                Box(
                    Modifier.drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
                ) {
                    StickerContent(selected, data, k)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LayoutOption(stringResource(R.string.sticker_all), false, Modifier.weight(1f)) { onSelect(null) }
            LayoutOption(stringResource(R.string.sticker_save), false, Modifier.weight(1f), onSave)
            LayoutOption(stringResource(R.string.share), true, Modifier.weight(1f), onShare)
        }
    }
}

/** Métrica compacta: rótulo pequeno e valor em Barlow Condensed (unidade menor). */
@Composable
private fun MetricSlotItem(
    slot: ShareMetricSlot,
    dark: Boolean,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val color = if (dark) Brand.Ink else Color.White
    val shadow = if (dark) null else Shadow(color = Color.Black.copy(alpha = 0.5f), blurRadius = 8f)
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(
            text = slot.label.uppercase(),
            style = PassadaType.label.copy(shadow = shadow),
            color = color.copy(alpha = 0.85f),
            maxLines = 1, softWrap = false,
            modifier = Modifier.shrinkToFit(),
        )
        de.tadris.fitness.ui.components.MetricNumber(
            value = slot.value,
            modifier = Modifier.shrinkToFit(),
            style = PassadaType.numberL.copy(shadow = shadow),
            color = color,
            unitColor = color.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun MetricPickerDialog(
    availableInfo: List<WorkoutInformation>,
    onDismiss: () -> Unit,
    onSelect: (WorkoutInformation) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            LazyColumn {
                items(availableInfo) { info ->
                    ListItem(
                        headlineContent = { Text(stringResource(info.titleRes)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onSelect(info) },
                    )
                }
            }
        },
        confirmButton = {},
    )
}

/**
 * Se o conteúdo for mais largo que o espaço, encolhe por inteiro (texto e unidade juntos)
 * em vez de quebrar a linha ou cortar. Garante que nenhum número saia cortado na imagem.
 */
private fun Modifier.shrinkToFit(): Modifier = this.then(
    Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = androidx.compose.ui.unit.Constraints.Infinity))
        val maxW = constraints.maxWidth
        if (!constraints.hasBoundedWidth || placeable.width <= maxW) {
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val scale = maxW.toFloat() / placeable.width
            layout(maxW, kotlin.math.ceil(placeable.height * scale).toInt()) {
                placeable.placeWithLayer(0, 0) {
                    scaleX = scale; scaleY = scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                }
            }
        }
    }
)
