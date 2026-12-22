package com.lighteditor.app.core.models

import java.util.*

data class StabilizationPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Stabilization",
    val stabilizationType: StabilizationType = StabilizationType.SMOOTH_CAMERA,
    val smoothness: Float = 50.0f,
    val method: StabilizationMethod = StabilizationMethod.AUTO,
    val crop: Float = 10.0f,
    val autoScale: Boolean = true
)

enum class StabilizationType { SMOOTH_CAMERA, FLOOR, OBJECT, RELATIVE }
enum class StabilizationMethod { AUTO, SUBSPACE, EUCLIDEAN, AFFINE, HOMOGRAPHY }