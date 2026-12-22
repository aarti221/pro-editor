package com.lighteditor.app.core.models

import java.time.Duration
import java.util.*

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
    val transition: TransitionEffect? = null,
    val textOverlays: MutableList<TextOverlayEffect> = mutableListOf()
)