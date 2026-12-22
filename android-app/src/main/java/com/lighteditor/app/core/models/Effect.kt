package com.lighteditor.app.core.models

import java.util.*

sealed class Effect {
    val id: String = java.util.UUID.randomUUID().toString()
    val name: String
    var isEnabled: Boolean = true
}

data class TransitionEffect(
    override val name: String = "Transition",
    val transitionType: TransitionType = TransitionType.FADE,
    val duration: Duration = Duration.ofSeconds(0.5),
    val direction: Int = 1
) : Effect()

enum class TransitionType {
    FADE, SLIDE, WIPE, SPIN, MASK, DISSOLVE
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

data class Keyframe(
    val id: String = java.util.UUID.randomUUID().toString(),
    val property: KeyframeProperty,
    val time: Double,
    val value: Float
)

enum class KeyframeProperty {
    POSITION_X, POSITION_Y, SCALE, ROTATION, OPACITY, VOLUME
}

data class TextOverlayEffect(
    override val name: String = "Text",
    val text: String = "Your text here",
    val fontSize: Float = 24.0f,
    val color: Int = android.graphics.Color.WHITE,
    val position: Pair<Float, Float> = Pair(0.5f, 0.5f),
    val animation: TextAnimation = TextAnimation.NONE
)

enum class TextAnimation {
    NONE, FADE_IN, SLIDE_IN, TYPEWRITER, ANIMATED
}