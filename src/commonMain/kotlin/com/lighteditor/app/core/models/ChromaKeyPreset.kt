package com.lighteditor.app.core.models

import java.util.*

data class ChromaKeyPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Chroma Key",
    val color: Int = 0xFF00FF,
    val tolerance: Float = 0.5f,
    val softness: Float = 0.5f,
    val inversion: Boolean = false,
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f
)