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

data class Track(
    val id: String = java.util.UUID.randomUUID().toString(),
    val kind: TrackKind,
    val clips: MutableList<Clip> = mutableListOf()
)

enum class TrackKind { VIDEO, AUDIO, TEXT, OVERLAY }

data class Clip(
    val id: String = java.util.UUID.randomUUID().toString(),
    val videoPath: String? = null,
    val thumbnailPath: String? = null,
    var startTime: Duration = Duration.ZERO,
    var endTime: Duration = Duration.ZERO,
    var isSelected: Boolean = false,
    var isTrimming: Boolean = false,
    var speed: Float = 1.0f,
    var isReversed: Boolean = false,
    var volume: Float = 1.0f,
    val isAudioOnly: Boolean = false,
    val keyframes: MutableList<Keyframe> = mutableListOf(),
    val chromaKey: ChromaKeyPreset? = null,
    val tracking: TrackingPreset? = null,
    val speedCurve: SpeedCurve? = null,
    val colorGrading: ColorGradingWheel? = null,
    val audioEffects: MutableList<AudioEffectPreset> = mutableListOf(),
    val stabilization: StabilizationPreset? = null,
    val pip: PipPreset? = null,
    val blendMode: BlendModePreset? = null,
    val lut: LutPreset? = null,
    val colorSpace: ColorSpacePreset? = null,
    val originalColorSpace: ColorSpacePreset? = null
)

// Duration helper
typealias Duration = kotlin.duration.Duration