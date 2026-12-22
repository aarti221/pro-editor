package com.lighteditor.app.core.models

import java.util.*

data class StabilizationPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Stabilization",
    val stabilizationType: StabilizationType = StabilizationType.SMOOTH_CAMERA,
    val smoothness: Float = 50.0f, // 0-100%
    val method: StabilizationMethod = StabilizationMethod.AUTO,
    val crop: Float = 10.0f, // Percentage of crop to remove black edges
    val autoScale: Boolean = true,
    val isEnabled: Boolean = false
)

enum class StabilizationType {
    SMOOTH_CAMERA,     // Standard camera smoothing
    FLOOR,             // Floor stabilization (for drone footages)
    OBJECT,            // Object tracking stabilization
    RELATIVE           // Relative to another clip
}

enum class StabilizationMethod {
    AUTO,              // Auto-detect best method
    SUBSPACE,          // Subspace method
    EUCLIDEAN,         // Euclidean transformation
    AFFINE,            // Affine transformation
    HOMOGRAPHY         // Homography (perspective)
)