package com.lighteditor.app.core.models

import java.util.*

data class AudioEffectPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Audio Effect",
    val effectType: EffectType = EffectType.COMPRESSOR,
    val parameters: Map<String, Float> = mutableMapOf(),
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f
)

enum class EffectType {
    COMPRESSOR,    // Dynamics compression
    NOISE_GATE,    // Noise suppression
    REVERB,        // Hall/reverb effect
    EQUALIZER,     // EQ filter
    LIMITER        // True peak limiter
}