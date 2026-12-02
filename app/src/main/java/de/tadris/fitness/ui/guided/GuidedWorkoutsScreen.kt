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
package de.tadris.fitness.ui.guided

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Interval
import de.tadris.fitness.data.IntervalSet
import de.tadris.fitness.ui.components.PassadaCard
import de.tadris.fitness.ui.components.PassadaTag
import de.tadris.fitness.ui.components.SkewShape
import de.tadris.fitness.ui.dashboard.BigActionButton
import de.tadris.fitness.ui.dashboard.PassadaTopBar
import de.tadris.fitness.ui.theme.PassadaTheme
import de.tadris.fitness.ui.theme.PassadaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Um passo do treino: o que a voz anuncia e quanto tempo dura (s). */
private enum class StepKind { WARMUP, WALK, WALK_FAST, RUN, RUN_FAST, EASY, COOLDOWN }

private data class GuidedStep(val kind: StepKind, val seconds: Int)

private data class GuidedTemplate(val title: Int, val description: Int, val level: Int, val steps: List<GuidedStep>) {
    val totalSeconds get() = steps.sumOf { it.seconds }
}

private fun rep(times: Int, vararg block: GuidedStep) = List(times) { block.toList() }.flatten()
private fun s(kind: StepKind, min: Double) = GuidedStep(kind, (min * 60).toInt())

private val TEMPLATES = run {
    val WARMUP = StepKind.WARMUP; val WALK = StepKind.WALK; val WALK_FAST = StepKind.WALK_FAST
    val RUN = StepKind.RUN; val RUN_FAST = StepKind.RUN_FAST; val EASY = StepKind.EASY; val COOLDOWN = StepKind.COOLDOWN
    listOf(
        GuidedTemplate(R.string.guided_c25k1, R.string.guided_c25k1_desc, R.string.guided_level_beginner,
            listOf(s(WARMUP, 5.0)) + rep(8, s(RUN, 1.0), s(WALK, 1.5)) + listOf(s(COOLDOWN, 5.0))),
        GuidedTemplate(R.string.guided_c25k3, R.string.guided_c25k3_desc, R.string.guided_level_beginner,
            listOf(s(WARMUP, 5.0)) + rep(2, s(RUN, 1.5), s(WALK, 1.5), s(RUN, 3.0), s(WALK, 3.0)) + listOf(s(COOLDOWN, 5.0))),
        GuidedTemplate(R.string.guided_c25k6, R.string.guided_c25k6_desc, R.string.guided_level_intermediate,
            listOf(s(WARMUP, 5.0), s(RUN, 5.0), s(WALK, 3.0), s(RUN, 8.0), s(WALK, 3.0), s(RUN, 5.0), s(COOLDOWN, 5.0))),
        GuidedTemplate(R.string.guided_walk, R.string.guided_walk_desc, R.string.guided_level_beginner,
            listOf(s(WARMUP, 5.0)) + rep(5, s(WALK_FAST, 3.0), s(WALK, 2.0)) + listOf(s(COOLDOWN, 3.0))),
        GuidedTemplate(R.string.guided_fartlek, R.string.guided_fartlek_desc, R.string.guided_level_intermediate,
            listOf(s(WARMUP, 5.0)) + rep(6, s(RUN_FAST, 1.0), s(EASY, 2.0)) + listOf(s(COOLDOWN, 3.0))),
        GuidedTemplate(R.string.guided_3030, R.string.guided_3030_desc, R.string.guided_level_advanced,
            listOf(s(WARMUP, 10.0)) + rep(10, s(RUN_FAST, 0.5), s(EASY, 0.5)) + listOf(s(COOLDOWN, 5.0))),
    )
}

private fun stepText(context: Context, step: GuidedStep): String {
    val res = when (step.kind) {
        StepKind.WARMUP -> R.string.guided_say_warmup
        StepKind.WALK -> R.string.guided_say_walk
        StepKind.WALK_FAST -> R.string.guided_say_walk_fast
        StepKind.RUN -> R.string.guided_say_run
        StepKind.RUN_FAST -> R.string.guided_say_run_fast
        StepKind.EASY -> R.string.guided_say_easy
        StepKind.COOLDOWN -> R.string.guided_say_cooldown
    }
    val m = step.seconds / 60
    val sec = step.seconds % 60
    val duration = when {
        m > 0 && sec > 0 -> context.getString(R.string.guided_min_sec, m, sec)
        m > 0 -> context.resources.getQuantityString(R.plurals.guided_minutes, m, m)
        else -> context.getString(R.string.guided_seconds, sec)
    }
    return context.getString(res, duration)
}

/** Grava o modelo como um conjunto de intervalos (o mesmo que a gravação já usa com voz). */
private fun install(context: Context, t: GuidedTemplate): Long {
    val dao = Instance.getInstance(context).db.intervalDao()
    val base = System.currentTimeMillis() * 100
    val set = IntervalSet().apply { id = base; name = context.getString(t.title); state = IntervalSet.STATE_VISIBLE }
    dao.insertIntervalSet(set)
    t.steps.forEachIndexed { i, step ->
        dao.insertInterval(Interval().apply {
            id = base + i + 1
            setId = base
            name = stepText(context, step)
            delayMillis = step.seconds * 1000L
        })
    }
    return base
}

/** Treinos guiados: modelos prontos que viram intervalos com voz na gravação. */
@Composable
fun GuidedWorkoutsScreen(onBack: () -> Unit, onManage: () -> Unit) {
    val context = LocalContext.current
    val pc = PassadaTheme.colors
    val scope = rememberCoroutineScope()
    var added by remember { mutableStateOf(setOf<Int>()) }

    Scaffold(containerColor = pc.bg, topBar = { PassadaTopBar(stringResource(R.string.guided_title), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.guided_intro), style = MaterialTheme.typography.bodyMedium, color = pc.muted)
            TEMPLATES.forEach { t ->
                PassadaCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(t.title).uppercase(), style = PassadaType.title2, color = pc.ink, modifier = Modifier.weight(1f))
                        PassadaTag(stringResource(t.level), container = pc.s2, content = pc.ink)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.guided_total, t.totalSeconds / 60) + " · " + stringResource(t.description),
                        style = MaterialTheme.typography.bodySmall, color = pc.muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    // faixa do treino: cada bloco proporcional ao tempo, cor pela intensidade
                    Row(Modifier.fillMaxWidth().height(14.dp).clip(SkewShape(16f, 3.dp))) {
                        t.steps.forEach { st ->
                            val color = when (st.kind) {
                                StepKind.RUN_FAST -> pc.coral
                                StepKind.RUN, StepKind.WALK_FAST -> pc.coral.copy(alpha = 0.7f)
                                StepKind.WARMUP, StepKind.COOLDOWN -> pc.s2
                                else -> pc.lime.copy(alpha = 0.55f)
                            }
                            Box(Modifier.weight(st.seconds.toFloat()).height(14.dp).background(color))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val done = t.title in added
                    BigActionButton(
                        stringResource(if (done) R.string.guided_added else R.string.guided_add).uppercase(), null,
                        {
                            if (!done) scope.launch {
                                withContext(Dispatchers.IO) { install(context, t) }
                                added = added + t.title
                                Toast.makeText(context, R.string.guided_added_hint, Toast.LENGTH_LONG).show()
                            }
                        },
                        container = if (done) pc.s2 else pc.coral,
                        content = if (done) pc.ink else androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
            Text(
                stringResource(R.string.guided_manage), style = MaterialTheme.typography.labelLarge, color = pc.coralText,
                modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onManage).padding(vertical = 10.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
