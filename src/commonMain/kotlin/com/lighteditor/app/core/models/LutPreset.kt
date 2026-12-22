package com.lighteditor.app.core.models

import java.util.*

data class LutPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "LUT",
    val category: LutCategory = LutCategory.COLOR,
    val description: String = "",
    val lookupTable: Map<Pair<Float, Float>, Pair<Float, Float>> = mutableMapOf(),
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f,
    val cubeFormat: Boolean = false,
    val sortKey: Int = 0
)

enum class LutCategory { COLOR, VINTAGE, B&W, PORTRAIT, CINEMATIC, LOG, ARTISTIC, CORRECTION }