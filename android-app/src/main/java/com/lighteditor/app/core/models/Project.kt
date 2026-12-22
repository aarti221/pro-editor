package com.lighteditor.app.core.models

import java.util.*

data class Project(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "New Project",
    val createdAt: Long = System.currentTimeMillis(),
    var tracks: MutableList<Track> = mutableListOf(),
    var currentTime: Double = 0.0,
    var exportProgress: Float = 0.0f,
    var exportStatus: ExportStatus = ExportStatus.IDLE
)

enum class ExportStatus {
    IDLE, EXPORTING, EXPORTED, ERROR
}

data class ClipKeyframes(
    val clipId: String,
    val keyframes: MutableList<Keyframe> = mutableListOf()
)