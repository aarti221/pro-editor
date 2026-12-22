package com.lighteditor.app.core.models

import java.util.*

data class PipPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "PiP",
    val position: Pair<Float, Float> = Pair(0.5f, 0.5f),
    val scale: Float = 0.5f,
    val opacity: Float = 1.0f,
    val mask: StabilizationPreset? = null,
    val isEnabled: Boolean = false
)