package com.lighteditor.app.core.models

import java.util.*

data class BlendModePreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Blend Mode",
    val mode: BlendMode = BlendMode.NORMAL,
    val opacity: Float = 1.0f,
    val tint: Int = 0xFFFFFFFF,
    val isEnabled: Boolean = true
)

enum class BlendMode { NORMAL, ADD, SUBTRACT, MULTIPLY, SCREEN, OVERLAY, LIGHTEN, DARKEN, COLOR_DODGE, COLOR_BURN, DIFFERENCE, EXCLUSION }