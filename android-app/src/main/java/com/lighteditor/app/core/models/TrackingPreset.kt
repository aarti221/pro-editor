package com.lighteditor.app.core.models

import java.util.*

data class TrackingPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Tracking",
    val trackType: TrackType = TrackType.COLOR,
    val color: Int = 0xFFFF00, // Default yellow for color tracking
    val searchRegion: Int = 10, // Pixels to search around feature
    val accuracy: Float = 0.8f, // Detection accuracy (0.0 - 1.0)
    val isEnabled: Boolean = false,
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f
)

enum class TrackType {
    COLOR,    // Color-based tracking
    FACE,     // Face tracking
    MOTION,   // General motion tracking
    CUSTOM    // User-defined tracking area
)