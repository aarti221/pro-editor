package com.lighteditor.app.core.models

import java.util.*

data class PipPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "PiP",
    val position: Pair<Float, Float> = Pair(0.5f, 0.5f), // Normalized x, y (0-1)
    val scale: Float = 0.5f,     // Scale factor (0.1-2.0)
    val opacity: Float = 1.0f,   // Opacity (0.0-1.0)
    val mask: StabilizationPreset? = null,
    val isEnabled: Boolean = false
)