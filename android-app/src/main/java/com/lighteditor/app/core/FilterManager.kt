package com.lighteditor.app.core

import com.lighteditor.app.core.models.*
import com.github.arthenica.ffmpegkit.FFmpegKit
import com.github.arthenica.ffmpegkit.FFmpegKitConfig
import com.github.arthenica.ffmpegkit.FFmpegKitLogLevel
import java.io.File
import java.util.*

class FilterManager(private val appContext: android.content.ApplicationContext) {

    // Storage directory for downloaded filters
    private val filtersDir: File {
        val dir = File(appContext.externalFilesDir(null), "filters")
        dir.mkdirs()
        dir
    }

    // Default filter catalog (bundled with app, can be updated online)
    private val defaultCatalog = listOf(
        FilterPreset(
            name = "Vintage",
            category = FilterCategory.VINTAGE,
            description = "Classic vintage film look",
            parameters = mapOf(
                "temperature" to 0.8f,
                "tint" to 0.1f,
                "exposure" to 0.1f,
                "contrast" to 1.1f,
                "highlights" to -0.2f,
                "shadows" to 0.3f
            ),
            sortKey = 1
        ),
        FilterPreset(
            name = "Cinematic",
            category = FilterCategory.COLOR,
            description = "Cinematic color grading",
            parameters = mapOf(
                "temperature" to -0.3f,
                "tint" to 0.0f,
                "exposure" to 0.0f,
                "contrast" to 1.2f,
                "highlights" to -0.3f,
                "shadows" to 0.2f,
                "saturation" to 0.9f
            ),
            sortKey = 2
        ),
        FilterPreset(
            name = "Warm",
            category = FilterCategory.LIGHT,
            description = "Warm, sunny tones",
            parameters = mapOf(
                "temperature" to 1.2f,
                "exposure" to 0.1f,
                "highlights" to -0.1f,
                "shadows" to 0.1f
            ),
            sortKey = 3
        ),
        FilterPreset(
            name = "Cool",
            category = FilterCategory.LIGHT,
            description = "Cool, blue tones",
            parameters = mapOf(
                "temperature" to -1.2f,
                "exposure" to 0.0f,
                "shadows" to -0.1f
            ),
            sortKey = 4
        ),
        FilterPreset(
            name = "High Contrast",
            category = FilterCategory.COLOR,
            description = "High contrast, punchy look",
            parameters = mapOf(
                "contrast" to 1.5f,
                "highlights" to -0.4f,
                "shadows" to 0.3f,
                "saturation" to 1.1f
            ),
            sortKey = 5
        ),
        FilterPreset(
            name = "B&W Classic",
            category = FilterCategory.B&W,
            description = "Classic black and white",
            parameters = mapOf(
                "contrast" to 1.2f,
                "saturation" to 0.0f
            ),
            sortKey = 6
        ),
        FilterPreset(
            name = "Vibrant",
            category = FilterCategory.COLOR,
            description = "Vibrant, saturated colors",
            parameters = mapOf(
                "saturation" to 1.5f,
                "contrast" to 1.1f
            ),
            sortKey = 7
        ),
        FilterPreset(
            name = "Matte",
            category = FilterCategory.OVERLAY,
            description = "Matte finish, muted colors",
            parameters = mapOf(
                "contrast" to 0.9f,
                "saturation" to 0.8f
            ),
            sortKey = 8
        )
    )

    // Filter download URLs (simulated - in real app these would be CDN endpoints)
    private val filterDownloadUrls = mapOf(
        "vintage" to "https://example.com/filters/vintage.json",
        "cinematic" to "https://example.com/filters/cinematic.json",
        "warm" to "https://example.com/filters/warm.json",
        "cool" to "https://example.com/filters/cool.json",
        "high-contrast" to "https://example.com/filters/high_contrast.json",
        "bw-classic" to "https://example.com/filters/bw_classic.json",
        "vibrant" to "https://example.com/filters/vibrant.json",
        "matte" to "https://example.com/filters/matte.json"
    )

    // Download a single filter
    fun downloadFilter(preset: FilterPreset) {
        viewModelScope.launch {
            val url = filterDownloadUrls[preset.id] ?: ""
            if (url.isEmpty()) {
                // Use bundled default parameters
                preset.downloaded = true
                preset.downloadProgress = 1.0f
                return@launch
            }

            preset.downloadProgress = 0.0f
            preset.status = DownloadStatus.DOWNLOADING
            preset.lastAttempt = System.currentTimeMillis()

            // Simulate download with timeout
            // In real app: use OkHttp/Retrofit to download from URL
            val totalSize = 1024 * 1024 // 1MB sim
            var downloaded = 0

            // Simulated download loop (would be real network call)
            while (downloaded < totalSize && preset.downloadProgress < 1.0f) {
                downloaded += 1024 // 1KB sim increment
                val progress = downloaded.toFloat() / totalSize
                preset.downloadProgress = progress.coerceIn(0f, 1f)
                // TODO: Update UI via callback or LiveData
                Thread.sleep(10) // Simulate work
            }

            if (preset.downloadProgress >= 1.0f) {
                // Save filter file locally
                val filterFile = File(filtersDir, "${preset.id}.json")
                val json = buildString {
                    append("{\n")
                    append("  \"id\": \"${preset.id}\",\n")
                    append("  \"name\": \"${preset.name}\",\n")
                    append("  \"category\": \"${preset.category.name}\",\n")
                    append("  \"parameters\": {\n")
                    preset.parameters.entries.forEach { (key, value) ->
                        append("    \"${key}\": ${value.toString()},\n")
                    }
                    append("  }\n")
                    append("}")
                }
                filterFile.writeText(json)
                preset.downloaded = true
                preset.downloadProgress = 1.0f
                preset.status = DownloadStatus.COMPLETED
            } else {
                preset.status = DownloadStatus.FAILED
                preset.error = "Download timeout"
            }
        }
    }

    // Download all filters from catalog
    fun downloadAllFilters() {
        viewModelScope.launch {
            defaultCatalog.forEach { downloadFilter(it) }
        }
    }

    // Get a filter by ID (downloaded or from catalog)
    fun getFilter(presetId: String): FilterPreset? {
        // First check downloaded filters
        val downloadedFile = File(filtersDir, "${presetId}.json")
        if (downloadedFile.exists()) {
            return parseFilterFile(downloadedFile)
        }

        // Check default catalog
        return defaultCatalog.find { it.id == presetId }
    }

    // Parse filter from JSON file
    private fun parseFilterFile(file: File): FilterPreset? {
        try {
            val json = file.readText()
            val id = extractJsonValue(json, "id")
            val name = extractJsonValue(json, "name")
            val categoryStr = extractJsonValue(json, "category")
            val parameters = mutableMapOf<String, Float>()

            // Parse parameters entries
            val start = json.indexOf("\"parameters\": {")
            val end = json.lastIndexOf("}")
            if (start > 0 && end > start) {
                val paramsJson = json.substring(start + 15, end)
                val keyValuePairs = paramsJson.split(",")
                keyValuePairs.forEach { pair ->
                    val trimmed = pair.trim()
                    if (trimmed.contains(":")) {
                        val parts = trimmed.split(":")
                        if (parts.size == 2) {
                            val key = parts[0].trim().replace("\"", "").trim()
                            val value = parts[1].trim().toFloat()
                            parameters[key] = value
                        }
                    }
                }
            }

            val category = when (categoryStr) {
                "COLOR" -> FilterCategory.COLOR
                "LIGHT" -> FilterCategory.LIGHT
                "VINTAGE" -> FilterCategory.VINTAGE
                "MODERN" -> FilterCategory.MODERN
                "PORTRAIT" -> FilterCategory.PORTRAIT
                "ACTION" -> FilterCategory.ACTION
                "ARTISTIC" -> FilterCategory.ARTISTIC
                "B&W" -> FilterCategory.B&W
                "OVERLAY" -> FilterCategory.OVERLAY
                else -> FilterCategory.COLOR
            }

            return FilterPreset(
                id = id ?: UUID.randomUUID().toString(),
                name = name ?: "Filter",
                category = category,
                parameters = parameters,
                isDownloaded = true,
                downloadProgress = 1.0f
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val keyRegex = "\"${key}\":\\s*\"([^\"]+)\""
        val pattern = java.util.regex.Pattern.compile(keyRegex)
        val matcher = pattern.matcher(json)
        return if (matcher.find()) matcher.group(1) else null
    }

    // Apply filter to video using FFmpeg
    fun applyFilterToVideo(
        inputPath: String,
        outputPath: String,
        filter: FilterPreset,
        onProgress: (Float) -> Unit? = null
    ): Boolean {
        viewModelScope.launch {
            // Build FFmpeg filter chain from parameters
            val filterChain = buildFilterChain(filter)

            val command = "-i \"$inputPath\" $filterChain -c copy \"$outputPath\""

            FFmpegKit.run(command) { returnCode ->
                if (returnCode == 0) {
                    // Filter applied successfully
                    onProgress?.invoke(1.0f)
                    return@launch true
                } else {
                    FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                    val error = FFmpegKitConfig.getLastError
                    onProgress?.invoke(0.0f)
                    return@launch false
                }
            }
        }
        // Return placeholder - actual async
        return false
    }

    private fun buildFilterChain(filter: FilterPreset): String {
        val params = filter.parameters
        val parts = mutableListOf<String>()

        // Build filter filter string based on parameters
        // This is simplified - real FFmpeg filter syntax
        parts.add("-vf")

        // Color correction filter using format=gray or colorbalance
        // For simplicity, use curve/color commands
        if (params.containsKey("saturation")) {
            parts.add("saturation=${params["saturation"]}")
        }
        if (params.containsKey("contrast")) {
            parts.add("contrast=${params["contrast"]}")
        }
        if (params.containsKey("temperature") || params.containsKey("tint")) {
            // Apply basic color temperature/tint
            parts.add("colorbalance=")
            // temperature affects midtones, tint affects hue
        }

        // Vintage effect
        if (filter.category == FilterCategory.VINTAGE) {
            parts.add("oldfilm")
        }

        // B&W
        if (filter.category == FilterCategory.B&W) {
            parts.add("format=gray")
        }

        parts.add(":") // filter output separator

        parts.joinToString("")
    }

    // Mode: Basic vs Advanced
    data class ModeState(
        val isAdvanced: Boolean = false,
        val showProfessionalControls: Boolean = false
    )

    var mode by remember { mutableStateOf(ModeState()) }

    companion object {
        // Basic filter set (pre-downloaded, no internet needed)
        val basicFilters: List<FilterPreset> get() = defaultCatalog

        // Advanced filter set (includes downloadable + custom)
        val advancedFilters: List<FilterPreset> get() = defaultCatalog
    }
}