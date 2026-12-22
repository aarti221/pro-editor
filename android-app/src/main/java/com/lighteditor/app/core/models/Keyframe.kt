package com.lighteditor.app.core.models

import java.util.*

data class Keyframe(
    val id: String = java.util.UUID.randomUUID().toString(),
    val property: KeyframeProperty,
    val time: Double,  // in seconds from clip start
    val value: Float   // normalized value (0.0 to 1.0 or degrees, etc.)
)

enum class KeyframeProperty {
    POSITION_X, POSITION_Y, SCALE, ROTATION, OPACITY, VOLUME
}