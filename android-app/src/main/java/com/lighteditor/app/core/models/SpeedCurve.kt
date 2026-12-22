package com.lighteditor.app.core.models

import java.util.*
import kotlin.math.pow

data class SpeedCurve(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Speed Curve",
    val points: MutableList<SpeedPoint> = mutableListOf(),
    val loop: Boolean = false
)

data class SpeedPoint(
    val id: String = java.util.UUID.randomUUID().toString(),
    val time: Double,  // in seconds from clip start
    val value: Float,  // speed multiplier (0.5 = half speed, 2.0 = 2x)
    val easing: Easing = Easing.LINEAR
)

enum class Easing {
    LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT, CUSTOM
}