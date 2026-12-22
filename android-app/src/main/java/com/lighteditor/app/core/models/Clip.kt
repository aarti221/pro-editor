package com.lighteditor.app.core.models

import java.time.Duration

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
    var volume: Float = 1.0f,  // Added: audio volume control
    val isAudioOnly: Boolean = false  // Added: flag for audio-only clips
)