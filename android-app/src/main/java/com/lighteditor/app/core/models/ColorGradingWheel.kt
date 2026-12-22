package com.lighteditor.app.core.models

import java.util.*

data class ColorGradingWheel(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Color Wheel",
    val category: ColorGradingCategory = ColorGradingCategory.MIDTONES,
    var shadows: Float = 0.0f,    // -1.0 to 1.0
    var midtones: Float = 0.0f,  // -1.0 to 1.0
    var highlights: Float = 0.0f, // -1.0 to 1.0
    var saturation: Float = 0.0f, // -1.0 to 1.0
    var contrast: Float = 0.0f,   // -1.0 to 1.0
    var temperature: Float = 0.0f, // -1.0 (cool) to 1.0 (warm)
    var tint: Float = 0.0f,       // -1.0 (green) to 1.0 (magenta)
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false
)

enum class ColorGradingCategory {
    SHADOWS,    // Shadow color wheel
    MIDTONES,   // Midtone color wheel (most used)
    HIGHLIGHTS, // Highlight color wheel
    SATURATION, // Saturation adjustment
    TEMPERATURE, // Temperature (warm/cool)
    TINT        // Tint (green/magenta)
)