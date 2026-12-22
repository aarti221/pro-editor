package com.lighteditor.app.core.models

import java.util.*

data class Keyframe(
    val id: String = java.util.UUID.randomUUID().toString(),
    val property: KeyframeProperty,
    val time: Double,  // in seconds
    val value: Float
)

enum class KeyframeProperty {
    POSITION_X, POSITION_Y, SCALE, ROTATION, OPACITY, VOLUME
}