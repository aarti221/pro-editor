package com.lighteditor.app.core.models

import java.util.*

data class FilterPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Filter",
    val category: FilterCategory = FilterCategory.COLOR,
    val description: String = "",
    val thumbnailPath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0.0f,
    val parameters: Map<String, Float> = mutableMapOf(),
    val sortKey: Int = 0
)

enum class FilterCategory {
    COLOR, LIGHT, VINTAGE, MODERN, PORTRAIT, ACTION, ARTISTIC, B&W, OVERLAY
}

data class FilterDownloadInfo(
    val presetId: String,
    val url: String,
    val fileName: String,
    val fileSize: Long,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.PENDING,
    val lastAttempt: Long = 0,
    val error: String? = null
)

enum class DownloadStatus {
    PENDING, DOWNLOADING, COMPLETED, FAILED, CANCELED
}