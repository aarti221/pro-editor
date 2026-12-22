package com.lighteditor.app.core.models

import java.util.*

data class TrackingPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Tracking",
    val trackType: TrackType = TrackType.COLOR,
    val color: Int = 0xFFFF00,
    val searchRegion: Int = 10,
    val accuracy: Float = 0.8f,
    val isEnabled: Boolean = false,
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f
)

enum class TrackType { COLOR, FACE, MOTION, CUSTOM }