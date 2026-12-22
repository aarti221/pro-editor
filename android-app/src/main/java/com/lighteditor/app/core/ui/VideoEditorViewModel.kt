package com.lighteditor.app.core.ui

import com.lighteditor.app.core.FilterManager
import com.lighteditor.app.core.models.*
import com.lighteditor.app.core.models.FilterPreset.FilterCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.viewModelScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.ApplicationContext
import android.content.Context
import android.widget.Toast
import com.github.arthenica.ffmpegkit.FFmpegKit
import com.github.arthenica.ffmpegkit.FFmpegKitConfig
import com.github.arthenica.ffmpegkit.FFmpegKitLogLevel
import java.io.File

class VideoEditorViewModel(
    private val importVideoLauncher: ActivityResultLauncher<Intent>,
    private val applicationContext: ApplicationContext
) : ViewModel() {

    // Project state
    private val _project = MutableStateFlow(Project())
    val project: Flow<Project> = _project.asFlow()

    // UI state
    private val _uiState = MutableStateFlow(UiState.INITIAL)
    val uiState: Flow<UiState> = _uiState.asFlow()

    // Current selection
    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: Flow<String?> = _selectedClipId.asFlow()

    // Import result
    private val _importedUri = MutableStateFlow<Uri?>(null)
    val importedUri: Flow<Uri?> = _importedUri.asFlow()

    // Trim operations map: clipId -> (start, end)
    private val _trimOperations = MutableStateFlow<Map<String, Pair<Duration, Duration>>>()
    val trimOperations: Flow<Map<String, Pair<Duration, Duration>>> = _trimOperations.asFlow()

    // Keyframe operations
    private val _keyframeOperations = MutableStateFlow<Map<String, List<Keyframe>>>()
    val keyframeOperations: Flow<Map<String, List<Keyframe>>> = _keyframeOperations.asFlow()

    // Filter management
    private val _filterManager = FilterManager(applicationContext)
    val filterPresets by lazy { _filterManager.defaultCatalog }
    val downloadedFilters by _filterManager.filterPresets.asFlow()
    val isDownloading by MutableStateFlow(false)
    val downloadProgress by MutableStateFlow(0f)
    val downloadError by MutableStateFlow<String?>(null)

    // Mode: Basic vs Advanced
    private val _mode = MutableStateFlow(FilterManager.ModeState())
    val mode: Flow<FilterManager.ModeState> = _mode.asFlow()

    init {
        viewModelScope.launch {
            _project.value = Project()
        }
    }

    data class UiState(
        object INITIAL : UiState(),
        var isImporting: Boolean = false,
        var isExporting: Boolean = false,
        var exportProgress: Float = 0f,
        var selectedTrackIndex: Int = -1,
        var selectedClipIndex: Int = -1,
        var showingAddTrackMenu: Boolean = false,
        var showingExportDialog: Boolean = false,
        var exportError: String? = null
    )

    // Project actions
    fun importVideo() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true)
            val intent = android.content.Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.setType("video/*")
            importVideoLauncher.launch(intent)
        }
    }

    fun onImportResult(uri: Uri?) {
        viewModelScope.launch {
            _importedUri.value = uri
            _uiState.value = _uiState.value.copy(isImporting = false)
            if (uri != null) {
                val newClip = Clip(
                    videoPath = uri.toString(),
                    startTime = java.time.Duration.ZERO,
                    endTime = java.time.Duration.ofSeconds(60),
                    isSelected: true
                )

                val currentProject = _project.value
                var newTracks = mutableListOf(currentProject.tracks)

                if (newTracks.isEmpty()) {
                    newTracks.add(Track(kind = Track.TrackKind.VIDEO))
                }

                val firstTrack = newTracks[0]
                firstTrack.clips.add(newClip)
                newTracks[0] = firstTrack

                _project.value = currentProject.copy(tracks = newTracks)
                _selectedClipId.value = newClip.id

                Toast.makeText(
                    applicationContext,
                    "Video imported successfully",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    applicationContext,
                    "Video import cancelled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Filter: Download a preset
    fun downloadFilter(presetId: String) {
        viewModelScope.launch {
            isDownloading.value = true
            downloadError.value = null
            downloadProgress.value = 0f

            _filterManager.downloadFilter(filterPresets.find { it.id == presetId }!!
            )

            isDownloading.value = false
            downloadProgress.value = 1f
        }
    }

    // Filter: Download all
    fun downloadAllFilters() {
        viewModelScope.launch {
            isDownloading.value = true
            _filterManager.downloadAllFilters()
            isDownloading.value = false
        }
    }

    // Filter: Get filter by ID (downloaded or bundled)
    fun getFilter(presetId: String): FilterPreset? = _filterManager.getFilter(presetId)

    // Filter: Apply filter to current clip
    fun applyFilter(presetId: String) {
        val filter = _filterManager.getFilter(presetId)!!
        val currentProject = _project.value

        // Find selected clip
        val selectedClip = selectedClipId.value?.let { id ->
            currentProject.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
        }

        if (selectedClip == null || selectedClip.videoPath == null) {
            Toast.makeText(
                applicationContext,
                "Select a clip first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val outputDir = File(applicationContext.externalFilesDir(null))
        outputDir.mkdirs()
        val outputFile = File(outputDir, "filtered_${selectedClip.id}.mp4")

        val success = _filterManager.applyFilterToVideo(
            selectedClip.videoPath,
            outputFile.absolutePath,
            filter
        ) { progress ->
            // Update export progress with filter progress
        }

        if (success) {
            // Add filtered clip to project
            var newTracks = mutableListOf(currentProject.tracks)
            val firstTrack = newTracks[0]
            val filteredClip = Clip(
                videoPath = outputFile.absolutePath,
                startTime = selectedClip.startTime,
                endTime = selectedClip.endTime,
                isSelected: true
            )
            firstTrack.clips.add(filteredClip)
            newTracks[0] = firstTrack

            _project.value = currentProject.copy(tracks = newTracks)
            _selectedClipId.value = filteredClip.id

            Toast.makeText(
                applicationContext,
                "Filter applied successfully",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                applicationContext,
                "Failed to apply filter",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Filter: Switch between Basic/Advanced mode
    fun setMode(isAdvanced: Boolean) {
        _mode.value = FilterManager.ModeState(isAdvanced = isAdvanced)
    }

    // Filter: Get mode state
    fun getMode(): FilterManager.ModeState = _mode.value

    // Trim operations
    fun trimClipStart(clipId: String, newStart: Duration) {
        viewModelScope.launch {
            val currentProject = _project.value
            var newTracks = mutableListOf(currentProject.tracks)

            for (track in newTracks) {
                for (i in 0 until track.clips.size) {
                    if (track.clips[i].id == clipId) {
                        val currentEnd = track.clips[i].endTime
                        val effectiveStart = newStart.coerceIn(Duration.ZERO, currentEnd - java.time.Duration.ofSeconds(1))

                        track.clips[i] = track.clips[i].copy(startTime = effectiveStart)
                        val currentOps = _trimOperations.value or emptyMap()
                        _trimOperations.value = currentOps + (clipId to Pair(effectiveStart, track.clips[i].endTime))
                        break
                    }
                }
            }

            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    fun trimClipEnd(clipId: String, newEnd: Duration) {
        viewModelScope.launch {
            val currentProject = _project.value
            var newTracks = mutableListOf(currentProject.tracks)

            for (track in newTracks) {
                for (i in 0 until track.clips.size) {
                    if (track.clips[i].id == clipId) {
                        val currentStart = track.clips[i].startTime
                        val effectiveEnd = newEnd.coerceIn(currentStart.plus(java.time.Duration.ofSeconds(1)), 
                            _project.value.tracks.flatMap { it.clips.map { it.endTime } }.max()!!)

                        track.clips[i] = track.clips[i].copy(endTime = effectiveEnd)
                        val currentOps = _trimOperations.value or emptyMap()
                        _trimOperations.value = currentOps + (clipId to Pair(track.clips[i].startTime, effectiveEnd))
                        break
                    }
                }
            }

            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    fun setClipVolume(clipId: String, volume: Float) {
        viewModelScope.launch {
            val currentProject = _project.value
            var newTracks = mutableListOf(currentProject.tracks)

            for (track in newTracks) {
                for (i in 0 until track.clips.size) {
                    if (track.clips[i].id == clipId) {
                        track.clips[i] = track.clips[i].copy(volume = volume.coerceIn(0f, 2f))
                        break
                    }
                }
            }

            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    fun addKeyframe(clipId: String, property: Keyframe.KeyframeProperty, time: Double, value: Float) {
        viewModelScope.launch {
            val currentProject = _project.value
            var newTracks = mutableListOf(currentProject.tracks)

            for (track in newTracks) {
                for (i in 0 until track.clips.size) {
                    if (track.clips[i].id == clipId) {
                        val existingIndex = track.clips[i].keyframes.indexOf { it.property == property && it.time == time }
                        if (existingIndex >= 0) {
                            track.clips[i].keyframes[existingIndex] = Keyframe(property = property, time = time, value = value)
                        } else {
                            track.clips[i].keyframes.add(Keyframe(property = property, time = time, value = value))
                            track.clips[i].keyframes.sortWith(Comparator { a, b -> a.time.compareTo(b.time) })
                        }

                        val currentKfs = _keyframeOperations.value or emptyList()
                        var updated = false
                        val newKeyframesList = mutableListOf(currentKfs.filter { it.clipId != clipId })
                        newKeyframesList.add(KeyframeOperation(clipId = clipId, keyframes = track.clips[i].keyframes))
                        _keyframeOperations.value = newKeyframesList.uniqueBy { kf.clipId }
                        break
                    }
                }
            }

            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    // Export project using FFmpegKit
    fun exportProject() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportProgress = 0f)

            val ops = _trimOperations.value
            val currentProject = _project.value

            val videoTrack = currentProject.tracks.firstOrNull { it.kind == Track.TrackKind.VIDEO }
            if (videoTrack == null || videoTrack.clips.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportError = "No video tracks found"
                )
                Toast.makeText(
                    applicationContext,
                    "No video tracks to export",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val firstClip = videoTrack.clips[0]
            val inputFile = firstClip.videoPath
            if (inputFile == null || inputFile.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportError = "No input video file specified"
                )
                Toast.makeText(
                    applicationContext,
                    "No input video file",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val startTime = ops[firstClip.id]?.first ?: java.time.Duration.ZERO
            val endTime = ops[firstClip.id]?.second ?: firstClip.endTime

            val startTimestamp = durationToFfmpegTimestamp(startTime)
            val endTimestamp = durationToFfmpegTimestamp(endTime)
            val duration = calculateDuration(startTime, endTime)

            val volumeFilter = firstClip.volume.coerceIn(0f, 2f) * 100

            val command = "-ss $startTimestamp -i \"$inputFile\" -t $duration -c copy -vol ${volumeFilter.roundToInt()} \"${applicationContext.externalFilesDir(null)}/light-editor-output.mp4\""

            FFmpegKit.run(command) { returnCode ->
                if (returnCode == 0) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        exportStatus = "Exported successfully"
                    )
                    Toast.makeText(
                        applicationContext,
                        "Export saved",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                    val error = FFmpegKitConfig.getLastError
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportError = "FFmpeg error: $error"
                    )
                    Toast.makeText(
                        applicationContext,
                        "Export failed: $error",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun durationToFfmpegTimestamp(duration: Duration): String {
        val seconds = duration.inSeconds
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        if (hours > 0) {
            "$hours:$minutes%02d:$secs%02d".format(minutes, secs)
        } else {
            "$minutes:$secs%02d".format(minutes, secs)
        }
    }

    private fun calculateDuration(start: Duration, end: Duration): Long {
        return (end - start).inSeconds
    }

    fun setExportError(error: String) {
        _uiState.value = _uiState.value.copy(exportError = error)
    }
}