package com.lighteditor.app.core.models

import java.util.*

data class FilterPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Filter",
    val category: FilterCategory = FilterCategory.COLOR,
    val description: String = "",
    val thumbnailPath: String? = null, // local or online URL
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f,
    val parameters: Map<String, Float> = mutableMapOf(),
    val sortKey: Int = 0  // for categorization ordering
)

enum class FilterCategory {
    COLOR,        // Color correction, LUTs, warmth
    LIGHT,        // Exposure, highlights, shadows
    VINTAGE,      // Film looks, nostalgia
    MODERN,       // Clean, cinematic, tech
    PORTRAIT,     // Skin beauty, portrait
    ACTION,       // Fast, dynamic, glitch
    ARTISTIC,     // Creative, experimental
    B&W,          // Black & white effects
    OVERLAY       // Textures, light leaks, dust
)

data class FilterDownloadInfo(
    val presetId: String,
    val url: String,        // CDN or server URL
    val fileName: String,   // local storage filename
    val fileSize: Long,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.PENDING,
    val lastAttempt: Long = 0, // timestamp
    val error: String? = null
)

enum class DownloadStatus {
    PENDING, DOWNLOADING, COMPLETED, FAILED, CANCELED
}