package com.notebookplush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.notebookplush.model.BaseColor
import com.notebookplush.model.BaseColorPresets
import com.notebookplush.model.Palette
import kotlin.math.roundToInt

/** The palette around, for the few colors that are not in the Material theme. */
internal val LocalPalette = staticCompositionLocalOf { Palette(BaseColor.Default) }

/** The accent as picked, for the light theme and the dark one. */
internal val AccentOnLight = Color(0xFF416DA7)
internal val AccentOnDark = Color(0xFFA8C8FF)

/** Ready-made base colors, and a slider each for hue and saturation. The app itself shows the result as it is set. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BaseColorPicker(base: BaseColor, onChanged: (BaseColor) -> Unit) {
    val colors = MaterialTheme.colors
    val accent = if (colors.isLight) AccentOnLight else AccentOnDark
    val hues = remember(base.saturation, accent) {
        (0..360 step 20).map { Palette(BaseColor(it % 360, base.saturation)).tone(accent) }
    }
    val saturations = remember(base.hue, accent) { (0..100 step 20).map { Palette(BaseColor(base.hue, it)).tone(accent) } }
    Column {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BaseColorPresets.forEach { (name, preset) ->
                val chosen = preset == base
                Box(Modifier.size(36.dp).clip(CircleShape)
                    .selectable(chosen, role = Role.RadioButton) { onChanged(preset) }
                    .semantics { contentDescription = name }
                    .then(if (chosen) Modifier.border(2.dp, colors.onSurface.copy(alpha = .7f), CircleShape) else Modifier)
                    .padding(6.dp)
                    .background(remember(preset, accent) { Palette(preset).tone(accent) }, CircleShape))
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val hue = @Composable { modifier: Modifier ->
                GradientSlider("Hue", base.hue, 359, hues, modifier) { onChanged(base.copy(hue = it)) }
            }
            val saturation = @Composable { modifier: Modifier ->
                GradientSlider("Saturation", base.saturation, 100, saturations, modifier) { onChanged(base.copy(saturation = it)) }
            }
            // Side by side where each is still long enough to set with a finger.
            if (maxWidth >= 400.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                hue(Modifier.weight(1f))
                saturation(Modifier.weight(1f))
            } else Column {
                hue(Modifier)
                saturation(Modifier)
            }
        }
    }
}

@Composable
private fun GradientSlider(name: String, value: Int, last: Int, track: List<Color>, modifier: Modifier, onChanged: (Int) -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        // The slider's own track runs between the centers of its thumb at either end.
        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(10.dp).clip(CircleShape).background(Brush.horizontalGradient(track)))
        Slider(value.toFloat(), { onChanged(it.roundToInt()) }, Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = name },
            valueRange = 0f..last.toFloat(), colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colors.onSurface,
                activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent))
    }
}
