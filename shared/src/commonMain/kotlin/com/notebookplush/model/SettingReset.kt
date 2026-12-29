package com.notebookplush.model

import kotlin.math.roundToInt

/** What each setting is until it is changed, and what its reset puts back. */
object SettingDefaults {
    val Font = EditorFont.JetBrainsMono
    const val WordWrap = false
    const val IndentGuides = true
    const val Whitespace = false
    const val TabSize = 2
    const val AimPoint = false
    val ToolbarButtons = ToolbarButton.entries.filter { it.shownByDefault }.toSet()
    val SelectionPopupButtons = SelectionPopupButton.entries.filter { it.shownByDefault }.toSet()
    val MarkdownPopupButtons = MarkdownFormat.entries.filter { it.shownByDefault }.toSet()
    const val FullScreen = false
    val UiColor = BaseColor.Default
    const val BarOpacity = DefaultBarOpacity
    const val ShowLogo = true
    const val PreviewFitWidth = false
    const val PreviewBlackOnWhite = false
    const val MarkdownReference = true
    const val AutomaticUpdates = true
}

/**
 * A setting's way back to its default, as in Easynews: an arrow at the end of its row that is
 * always there and greyed while the setting is at its default, so a row keeps its shape as it is
 * set and a glance down the right edge says which were changed. [defaultLabel] is the default in
 * the row's own words (`On`, `2 spaces`), for the arrow's tooltip.
 */
class SettingReset(val atDefault: Boolean, val defaultLabel: String, val onReset: () -> Unit)

/** [value]'s reset: [default], called [defaultLabel], through [onChange], greyed while the two are equal. */
fun <T> resetTo(value: T, default: T, defaultLabel: String, onChange: (T) -> Unit): SettingReset =
    SettingReset(atDefault = value == default, defaultLabel = defaultLabel) { onChange(default) }

/** A switch's reset, its default said as the switch is: On or Off. */
fun resetTo(value: Boolean, default: Boolean, onChange: (Boolean) -> Unit): SettingReset =
    resetTo(value, default, if (default) "On" else "Off", onChange)

/**
 * A group's reset: greyed once every setting in it is at its default, and putting back only
 * those that are not, so a setting that was never touched is not written again.
 */
fun resetAll(settings: List<SettingReset>): SettingReset =
    SettingReset(atDefault = settings.all { it.atDefault }, defaultLabel = "all") {
        settings.filterNot { it.atDefault }.forEach { it.onReset() }
    }

/** A tab size as its row and its menu say it. */
fun tabSizeLabel(size: Int): String = "$size ${if (size == 1) "space" else "spaces"}"

/** A bar opacity as its row says it, in whole percent. */
fun opacityLabel(opacity: Float): String = "${(opacity * 100).roundToInt()}%"
