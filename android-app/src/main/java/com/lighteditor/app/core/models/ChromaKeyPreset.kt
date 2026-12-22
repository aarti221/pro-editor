package com.lighteditor.app.core.models

import java.util.*

data class ChromaKeyPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Chroma Key",
    val color: Int = 0xFF00FF, // Default magenta/green key
    val tolerance: Float = 0.5f, // Color tolerance (0.0 - 1.0)
    val softness: Float = 0.5f, // Edge softness (0.0 - 1.0)
    val inversion: Boolean = false,
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f
)