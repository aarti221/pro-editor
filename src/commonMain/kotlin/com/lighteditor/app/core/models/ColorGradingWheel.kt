package com.lighteditor.app.core.models

import java.util.*

data class ColorGradingWheel(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Color Wheel",
    val category: ColorGradingCategory = ColorGradingCategory.MIDTONES,
    var shadows: Float = 0.0f,
    var midtones: Float = 0.0f,
    var highlights: Float = 0.0f,
    var saturation: Float = 0.0f,
    var contrast: Float = 0.0f,
    var temperature: Float = 0.0f,
    var tint: Float = 0.0f,
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false
)

enum class ColorGradingCategory {
    SHADOWS, MIDTONES, HIGHLIGHTS, SATURATION, TEMPERATURE, TINT
}