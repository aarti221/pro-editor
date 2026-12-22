package com.lighteditor.app.core.models

import java.time.Duration
import java.util.*

/**
 * Base type for timeline effects. [Keyframe]/[KeyframeProperty] live in Keyframe.kt.
 */
sealed class Effect {
    val id: String = java.util.UUID.randomUUID().toString()
    abstract val name: String
    var isEnabled: Boolean = true
}

data class TransitionEffect(
    override val name: String = "Transition",
    val transitionType: TransitionType = TransitionType.FADE,
    val duration: Duration = Duration.ofMillis(500),
    val direction: Int = 1
) : Effect()

enum class TransitionType(val displayName: String) {
    FADE("Fade"), SLIDE("Slide"), WIPE("Wipe"), SPIN("Spin"), MASK("Mask"), DISSOLVE("Dissolve")
}

data class FilterEffect(
    override val name: String = "Filter",
    val filterType: FilterType = FilterType.GRAYSCALE,
    val intensity: Float = 1.0f
) : Effect()

enum class FilterType {
    GRAYSCALE, SEPIA, VINTAGE, NORMAL, CUSTOM_LUT
}

data class ColorCorrectionEffect(
    override val name: String = "Color Correction",
    val brightness: Float = 0.0f,
    val contrast: Float = 0.0f,
    val saturation: Float = 0.0f,
    val hue: Float = 0.0f
) : Effect()

data class TextOverlayEffect(
    override val name: String = "Text",
    val text: String = "Your text here",
    val fontSize: Float = 24.0f,
    val color: Int = android.graphics.Color.WHITE,
    val position: Pair<Float, Float> = Pair(0.5f, 0.5f),
    val animation: TextAnimation = TextAnimation.NONE
) : Effect()

enum class TextAnimation(val displayName: String) {
    NONE("None"), FADE_IN("Fade In"), SLIDE_IN("Slide In"), TYPEWRITER("Typewriter"), ANIMATED("Animated")
}

/** A named text style offered by the text overlay screen. */
data class TextPreset(
    val name: String,
    val fontSize: Float,
    val color: Int,
    val animation: TextAnimation
)
