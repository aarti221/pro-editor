package com.lighteditor.app.core.models

import java.util.*

data class LutPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "LUT",
    val category: LutCategory = LutCategory.COLOR,
    val description: String = "",
    val lookupTable: Map<Pair<Float, Float>, Pair<Float, Float>> = mutableMapOf(), // input->output color mapping
    val thumbnailPath: String? = null, // local or online URL
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f,
    val cubeFormat: Boolean = false, // TRUENES vs .cube format
    val sortKey: Int = 0
)

enum class LutCategory {
    COLOR,        // Color grading LUTs
    VINTAGE,      // Film emulation LUTs
    B&W,          // Black & white conversion LUTs
    PORTRAIT,     // Skin tone LUTs
    CINEMATIC,    // Cinematic looks
    LOG,          // Log to Rec.709 conversion
    ARTISTIC,     // Creative/ experimental LUTs
    CORRECTION,   // Technical correction LUTs
}