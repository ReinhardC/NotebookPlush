package com.notebookplush.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The color the interface is built on: a [hue] of 0..359 and a [saturation] of 0..100. The theme sets how light it is. */
data class BaseColor(val hue: Int, val saturation: Int) {
    companion object {
        /** The blue of the notebook, which the palette was drawn in. */
        val Default = BaseColor(214, 44)
    }
}

/** A stored base color, brought onto the wheel. */
fun usableBaseColor(hue: Int, saturation: Int) = BaseColor(hue.coerceIn(0, 359), saturation.coerceIn(0, 100))

/** The colors Settings offers beside the sliders, by name. */
val BaseColorPresets: List<Pair<String, BaseColor>> = listOf(
    "Blue" to BaseColor.Default,
    "Teal" to BaseColor(180, 55),
    "Green" to BaseColor(140, 40),
    "Gold" to BaseColor(44, 70),
    "Orange" to BaseColor(22, 70),
    "Red" to BaseColor(355, 55),
    "Pink" to BaseColor(328, 50),
    "Purple" to BaseColor(268, 45),
    "Gray" to BaseColor(214, 0),
)

/** A base color as its row says it. */
fun baseColorLabel(base: BaseColor): String = BaseColorPresets.firstOrNull { it.second == base }?.first ?: "Custom"

/**
 * The app's colors in another base color. They were all picked around one blue; [tone] turns each
 * by as far as [base] is from that blue and scales its colorfulness alike. A yellow is far lighter
 * than a blue of the same HSL lightness, so each keeps its luminance instead: text has the same
 * contrast in every base color. With the default every color is exactly as it was picked.
 */
class Palette(val base: BaseColor) {
    private val turn = (base.hue - BaseColor.Default.hue).toFloat()
    private val strength = base.saturation / BaseColor.Default.saturation.toFloat()

    /** [picked] in the base color, or as it is when it is not one of the blues: the cream page, an error's red. */
    fun tone(picked: Color): Color {
        if (base == BaseColor.Default) return picked
        val (hue, chroma) = hueAndChroma(picked)
        if (chroma == 0f || apart(hue, BaseColor.Default.hue.toFloat()) > FamilyReach) return picked
        return atLuminance((hue + turn + 360f) % 360f, chroma * strength, picked.luminance())
    }

    /**
     * The color of a JSON value, or of bold, italic and code in Markdown, which says what kind of text
     * it is and so stays as [picked], unless the keys and headings have come to look like it: then it
     * takes the blue they have left.
     */
    fun valueTone(picked: Color): Color {
        val (hue, chroma) = hueAndChroma(picked)
        if (base.saturation < ColorfulSaturation || apart(hue, base.hue.toFloat()) > FamilyReach) return picked
        return atLuminance(BaseColor.Default.hue.toFloat(), chroma, picked.luminance())
    }

    /** An editor theme file with its colors in this palette. */
    fun editorTheme(json: String): String = json.lines().joinToString("\n") { line ->
        val value = ValueScopes.any { "\"$it" in line }
        HexColor.replace(line) { match ->
            val picked = Color(0xFF000000 or match.groupValues[1].toLong(16))
            "#" + ((if (value) valueTone(picked) else tone(picked)).toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
        }
    }

    /** Turns the plush notebook with the rest: a rotation of its hues that keeps their brightness. */
    val pictureMatrix: ColorMatrix? = if (base == BaseColor.Default) null else {
        val angle = turn / 180f * PI.toFloat()
        val c = cos(angle)
        val s = sin(angle)
        // The cloth is a photo with highlights and shadows, which more saturation than this would flatten.
        val k = strength.coerceAtMost(1.3f)
        val rotation = floatArrayOf(
            R + c * (1 - R) - s * R, G - c * G - s * G, B - c * B + s * (1 - B),
            R - c * R + s * .143f, G + c * (1 - G) + s * .140f, B - c * B - s * .283f,
            R - c * R - s * (1 - R), G - c * G + s * G, B + c * (1 - B) + s * B,
        )
        val luma = floatArrayOf(R, G, B)
        val values = FloatArray(20)
        for (row in 0..2) for (column in 0..2) values[row * 5 + column] = luma[column] * (1 - k) + rotation[row * 3 + column] * k
        values[18] = 1f
        ColorMatrix(values)
    }

    private companion object {
        /** How many degrees from a hue still read as that color. */
        const val FamilyReach = 30f
        /** Below this the keys are too grey to be taken for a colored value. */
        const val ColorfulSaturation = 15
        val ValueScopes = listOf("string.", "constant.", "markup.bold", "markup.italic", "markup.raw")
        val HexColor = Regex("#([0-9A-Fa-f]{6})")
        const val R = .213f
        const val G = .715f
        const val B = .072f
    }
}

private fun apart(a: Float, b: Float): Float = abs(a - b).let { minOf(it, 360f - it) }

/**
 * The color of [hue] and [chroma] whose luminance is [luminance], which grows with HSL lightness.
 * Going by chroma, how far the channels are apart, a pale blue becomes a pale green; at the HSL
 * saturation of a pale blue, which can be full, a green glares.
 */
private fun atLuminance(hue: Float, chroma: Float, luminance: Float): Color {
    fun at(lightness: Float): Color {
        val most = 1f - abs(2f * lightness - 1f)
        return Color.hsl(hue, if (most <= chroma) 1f else chroma / most, lightness)
    }
    var low = 0f
    var high = 1f
    repeat(12) {
        val middle = (low + high) / 2f
        if (at(middle).luminance() < luminance) low = middle else high = middle
    }
    return at(high)
}

private fun hueAndChroma(color: Color): Pair<Float, Float> {
    val high = maxOf(color.red, color.green, color.blue)
    val chroma = high - minOf(color.red, color.green, color.blue)
    if (chroma == 0f) return 0f to 0f
    val hue = 60f * when (high) {
        color.red -> ((color.green - color.blue) / chroma + 6f) % 6f
        color.green -> (color.blue - color.red) / chroma + 2f
        else -> (color.red - color.green) / chroma + 4f
    }
    return hue to chroma
}
