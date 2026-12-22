package com.lighteditor.app.core.models

import java.util.*

data class BlendModePreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Blend Mode",
    val mode: BlendMode = BlendMode.NORMAL,
    val opacity: Float = 1.0f, // 0.0-1.0
    val tint: Int = 0xFFFFFFFF.toInt(), // Tint color
    val isEnabled: Boolean = true
)

enum class BlendMode {
    NORMAL,     // Standard blend
    ADD,        // Additive blending
    SUBTRACT,   // Subtractive blending
    MULTIPLY,   // Multiply blending
    SCREEN,     // Screen blending
    OVERLAY,    // Overlay blending
    LIGHTEN,    // Lighten only
    DARKEN,     // Darken only
    COLOR_DODGE,// Color dodge (lighten)
    COLOR_BURN, // Color burn (darken)
    DIFFERENCE, // Difference blending
    EXCLUSION   // Exclusion blending
}