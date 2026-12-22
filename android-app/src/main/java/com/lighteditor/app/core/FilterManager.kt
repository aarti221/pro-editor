package com.lighteditor.app.core

import android.content.Context
import com.github.arthenica.ffmpegkit.FFmpegKit
import com.github.arthenica.ffmpegkit.ReturnCode
import com.lighteditor.app.core.models.DownloadStatus
import com.lighteditor.app.core.models.FilterCategory
import com.lighteditor.app.core.models.FilterDownloadInfo
import com.lighteditor.app.core.models.FilterPreset
import java.io.File
import java.util.*

/**
 * Owns the filter catalog, local (offline) storage of downloaded presets and
 * FFmpeg-based application of a filter to a video file.
 */
class FilterManager(private val appContext: Context) {

    // Storage directory for downloaded filters
    private val filtersDir: File
        get() = File(appContext.getExternalFilesDir(null) ?: appContext.filesDir, "filters")
            .apply { mkdirs() }

    // Default filter catalog (bundled with app, can be updated online)
    val defaultCatalog: List<FilterPreset> = DEFAULT_CATALOG

    // Filter download URLs (simulated - in a real app these would be CDN endpoints)
    private val filterDownloadUrls: Map<String, String> = mapOf(
        "vintage" to "https://example.com/filters/vintage.json",
        "cinematic" to "https://example.com/filters/cinematic.json",
        "warm" to "https://example.com/filters/warm.json",
        "cool" to "https://example.com/filters/cool.json",
        "high-contrast" to "https://example.com/filters/high_contrast.json",
        "bw-classic" to "https://example.com/filters/bw_classic.json",
        "vibrant" to "https://example.com/filters/vibrant.json",
        "matte" to "https://example.com/filters/matte.json"
    )

    /**
     * Downloads (or simulates the download of) a single filter and stores it
     * locally as JSON so it stays available offline. Returns the updated preset.
     */
    fun downloadFilter(preset: FilterPreset, onProgress: (Float) -> Unit = {}): FilterPreset {
        val url = filterDownloadUrls[preset.name.lowercase().replace(" ", "-")] ?: ""
        val json = buildString {
            append("{\n")
            append("  \"id\": \"${preset.id}\",\n")
            append("  \"name\": \"${preset.name}\",\n")
            append("  \"category\": \"${preset.category.name}\",\n")
            append("  \"sourceUrl\": \"$url\",\n")
            append("  \"parameters\": {\n")
            append(preset.parameters.entries.joinToString(",\n") { (key, value) ->
                "    \"$key\": $value"
            })
            append("\n  }\n")
            append("}")
        }
        File(filtersDir, "${preset.id}.json").writeText(json)
        onProgress(1.0f)
        return preset.copy(isDownloaded = true, downloadProgress = 1.0f)
    }

    /** Downloads every filter in the catalog, reporting overall progress 0..1. */
    fun downloadAllFilters(onProgress: (Float) -> Unit = {}): List<FilterPreset> {
        val total = defaultCatalog.size
        return defaultCatalog.mapIndexed { index, preset ->
            downloadFilter(preset) { p -> onProgress((index + p) / total) }
        }
    }

    /** Get a filter by ID (downloaded copy first, then the bundled catalog). */
    fun getFilter(presetId: String): FilterPreset? {
        val downloadedFile = File(filtersDir, "$presetId.json")
        if (downloadedFile.exists()) {
            parseFilterFile(downloadedFile)?.let { return it }
        }
        return defaultCatalog.find { it.id == presetId }
            ?: defaultCatalog.find { it.name.lowercase() == presetId.lowercase() }
    }

    fun downloadInfoFor(preset: FilterPreset): FilterDownloadInfo = FilterDownloadInfo(
        presetId = preset.id,
        url = filterDownloadUrls[preset.name.lowercase().replace(" ", "-")] ?: "",
        fileName = "${preset.id}.json",
        fileSize = File(filtersDir, "${preset.id}.json").length(),
        status = if (preset.isDownloaded) DownloadStatus.COMPLETED else DownloadStatus.PENDING
    )

    // Parse filter from JSON file
    private fun parseFilterFile(file: File): FilterPreset? {
        return try {
            val json = file.readText()
            val id = extractJsonValue(json, "id")
            val name = extractJsonValue(json, "name")
            val categoryStr = extractJsonValue(json, "category")
            val parameters = mutableMapOf<String, Float>()

            val start = json.indexOf("\"parameters\"")
            val end = json.lastIndexOf("}")
            if (start > 0 && end > start) {
                json.substring(start, end).split(",").forEach { pair ->
                    val kv = pair.split(":")
                    if (kv.size == 2 && kv[1].trim().toFloatOrNull() != null) {
                        val key = kv[0].trim().replace("\"", "").trim()
                        if (key.isNotEmpty()) parameters[key] = kv[1].trim().toFloat()
                    }
                }
            }

            val category = FilterCategory.entries.find { it.name == categoryStr } ?: FilterCategory.COLOR

            FilterPreset(
                id = id ?: UUID.randomUUID().toString(),
                name = name ?: "Filter",
                category = category,
                parameters = parameters,
                isDownloaded = true,
                downloadProgress = 1.0f
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val keyRegex = "\"$key\":\\s*\"([^\"]+)\""
        return java.util.regex.Pattern.compile(keyRegex).matcher(json).let {
            if (it.find()) it.group(1) else null
        }
    }

    /**
     * Applies [filter] to the video at [inputPath], writing the result to [outputPath].
     * Runs asynchronously on FFmpegKit; [onComplete] receives true when FFmpeg succeeded.
     */
    fun applyFilterToVideo(
        inputPath: String,
        outputPath: String,
        filter: FilterPreset,
        onProgress: (Float) -> Unit = {},
        onComplete: (Boolean) -> Unit = {}
    ) {
        val filterChain = buildFilterChain(filter)
        val command = "-y -i \"$inputPath\" $filterChain -c:a copy \"$outputPath\""

        FFmpegKit.executeAsync(command) { session ->
            val success = ReturnCode.isSuccess(session.returnCode)
            onProgress(if (success) 1.0f else 0.0f)
            onComplete(success)
        }
    }

    /** Builds the `-vf "..."` part of an FFmpeg command from a preset's parameters. */
    fun buildFilterChain(filter: FilterPreset): String {
        val params = filter.parameters
        val vf = mutableListOf<String>()

        val eq = mutableListOf<String>()
        params["saturation"]?.let { eq.add("saturation=${it.coerceIn(0f, 3f)}") }
        params["contrast"]?.let { eq.add("contrast=${it.coerceIn(0f, 2f)}") }
        params["exposure"]?.let { eq.add("brightness=${(it * 0.5f).coerceIn(-1f, 1f)}") }
        if (eq.isNotEmpty()) vf.add("eq=${eq.joinToString(":")}")

        params["temperature"]?.let { temp ->
            // Warm shifts toward red, cool toward blue.
            vf.add("colorbalance=rs=${(temp * 0.1f).coerceIn(-1f, 1f)}:bs=${(-temp * 0.1f).coerceIn(-1f, 1f)}")
        }
        params["tint"]?.let { tint -> vf.add("colorbalance=gm=${tint.coerceIn(-1f, 1f)}") }
        params["highlights"]?.let { vf.add("curves=all='0/0 0.5/0.5 1/${(1f + it * 0.2f).coerceIn(0f, 1f)}'") }
        params["shadows"]?.let { vf.add("curves=all='0/${(it * 0.2f).coerceAtLeast(0f)} 0.5/0.5 1/1'") }

        when (filter.category) {
            FilterCategory.VINTAGE -> vf.add("curves=vintage")
            FilterCategory.BW -> vf.add("hue=s=0")
            FilterCategory.PORTRAIT -> vf.add("unsharp=5:5:0.8")
            FilterCategory.ACTION -> vf.add("unsharp=5:5:1.0")
            else -> Unit
        }

        return if (vf.isEmpty()) "" else "-vf \"${vf.joinToString(",")}\""
    }

    // Mode: Basic vs Advanced
    data class ModeState(
        val isAdvanced: Boolean = false,
        val showProfessionalControls: Boolean = false
    )

    companion object {
        val DEFAULT_CATALOG: List<FilterPreset> = listOf(
            FilterPreset(
                name = "Vintage",
                category = FilterCategory.VINTAGE,
                description = "Classic vintage film look",
                parameters = mapOf(
                    "temperature" to 0.8f, "tint" to 0.1f, "exposure" to 0.1f,
                    "contrast" to 1.1f, "highlights" to -0.2f, "shadows" to 0.3f
                ),
                sortKey = 1
            ),
            FilterPreset(
                name = "Cinematic",
                category = FilterCategory.COLOR,
                description = "Cinematic color grading",
                parameters = mapOf(
                    "temperature" to -0.3f, "tint" to 0.0f, "exposure" to 0.0f,
                    "contrast" to 1.2f, "highlights" to -0.3f, "shadows" to 0.2f,
                    "saturation" to 0.9f
                ),
                sortKey = 2
            ),
            FilterPreset(
                name = "Warm",
                category = FilterCategory.LIGHT,
                description = "Warm, sunny tones",
                parameters = mapOf(
                    "temperature" to 1.2f, "exposure" to 0.1f,
                    "highlights" to -0.1f, "shadows" to 0.1f
                ),
                sortKey = 3
            ),
            FilterPreset(
                name = "Cool",
                category = FilterCategory.LIGHT,
                description = "Cool, blue tones",
                parameters = mapOf("temperature" to -1.2f, "exposure" to 0.0f, "shadows" to -0.1f),
                sortKey = 4
            ),
            FilterPreset(
                name = "High Contrast",
                category = FilterCategory.COLOR,
                description = "High contrast, punchy look",
                parameters = mapOf(
                    "contrast" to 1.5f, "highlights" to -0.4f,
                    "shadows" to 0.3f, "saturation" to 1.1f
                ),
                sortKey = 5
            ),
            FilterPreset(
                name = "BW Classic",
                category = FilterCategory.BW,
                description = "Classic black and white",
                parameters = mapOf("contrast" to 1.2f, "saturation" to 0.0f),
                sortKey = 6
            ),
            FilterPreset(
                name = "Vibrant",
                category = FilterCategory.COLOR,
                description = "Vibrant, saturated colors",
                parameters = mapOf("saturation" to 1.5f, "contrast" to 1.1f),
                sortKey = 7
            ),
            FilterPreset(
                name = "Matte",
                category = FilterCategory.OVERLAY,
                description = "Matte finish, muted colors",
                parameters = mapOf("contrast" to 0.9f, "saturation" to 0.8f),
                sortKey = 8
            )
        )

        // Basic filter set (bundled, no internet needed)
        val basicFilters: List<FilterPreset> get() = DEFAULT_CATALOG

        // Advanced filter set (downloaded presets are added to this at runtime)
        val advancedFilters: List<FilterPreset> get() = DEFAULT_CATALOG
    }
}
