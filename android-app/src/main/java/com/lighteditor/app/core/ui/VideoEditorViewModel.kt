package com.lighteditor.app.core.ui

import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.Keyframe
import com.lighteditor.app.core.models.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.viewModelScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.widget.Toast
import com.github.arthenica.ffmpegkit.FFmpegKit
import com.github.arthenica.ffmpegkit.FFmpegKitConfig
import com.github.arthenica.ffmpegkit.FFmpegKitLogLevel
import java.io.File

class VideoEditorViewModel(
    private val importVideoLauncher: ActivityResultLauncher<Intent>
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

    // Audio mixing state
    private val _audioMixLevel = MutableStateOf<Float>(1.0f)
    val audioMixLevel: Flow<Float> = _audioMixLevel.asFlow()
    private val _backgroundAudioPath = MutableStateFlow<String?>(null)
    val backgroundAudioPath: Flow<String?> = _backgroundAudioPath.asFlow()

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
                    applicationContext!!,
                    "Video imported successfully",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    applicationContext!!,
                    "Video import cancelled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun addTrack(kind: Track.TrackKind) {
        viewModelScope.launch {
            val currentProject = _project.value
            val newTracks = mutableListOf(currentProject.tracks)
            newTracks.add(Track(kind = kind))
            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    fun removeTrack(index: Int) {
        viewModelScope.launch {
            val currentProject = _project.value
            val newTracks = mutableListOf(currentProject.tracks)
            newTracks.removeAt(index)
            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    fun selectClip(trackIndex: Int, clipIndex: Int) {
        viewModelScope.launch {
            _selectedClipId.value = currentProject.value.tracks[trackIndex].clips[clipIndex].id
            _uiState.value = _uiState.value.copy(
                selectedTrackIndex = trackIndex,
                selectedClipIndex = clipIndex
            )
        }
    }

    fun deselectClip() {
        _selectedClipId.value = null
    }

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
                        // Add or update keyframe
                        val existingIndex = track.clips[i].keyframes.indexOf { it.property == property && it.time == time }
                        if (existingIndex >= 0) {
                            track.clips[i].keyframes[existingIndex] = Keyframe(property = property, time = time, value = value)
                        } else {
                            track.clips[i].keyframes.add(Keyframe(property = property, time = time, value = value))
                            // Sort by time
                            track.clips[i].keyframes.sortWith(Comparator { a, b -> a.time.compareTo(b.time) })
                        }

                        // Update keyframe operations
                        val currentKfs = _keyframeOperations.value or emptyList()
                        // Find and replace or add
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

    // Helper data class for keyframe operations state
    private data class KeyframeOperation(
        val clipId: String,
        val keyframes: MutableList<Keyframe>
    )

    // Export project using FFmpegKit
    fun exportProject() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportProgress = 0f)

            // Collect trim operations for video processing
            val ops = _trimOperations.value
            val currentProject = _project.value

            // Find the first video track and its clips
            val videoTrack = currentProject.tracks.firstOrNull { it.kind == Track.TrackKind.VIDEO }
            if (videoTrack == null || videoTrack.clips.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportError = "No video tracks found"
                )
                Toast.makeText(
                    applicationContext!!,
                    "No video tracks to export",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val firstClip = videoTrack.clips[0]

            // Input file
            val inputFile = firstClip.videoPath
            if (inputFile == null || inputFile.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportError = "No input video file specified"
                )
                Toast.makeText(
                    applicationContext!!,
                    "No input video file",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            // Background audio file (if any)
            val audioFile = _backgroundAudioPath.value

            // Output file path
            val outputDir = java.io.File(applicationContext!!.externalFilesDir(null))
            outputDir.mkdirs()
            val outputFile = java.io.File(outputDir, "light-editor-output.mp4")

            // Build FFmpeg command based on trim operations
            val startTime = ops[firstClip.id]?.first ?: java.time.Duration.ZERO
            val endTime = ops[firstClip.id]?.second ?: firstClip.endTime

            val startTimestamp = durationToFfmpegTimestamp(startTime)
            val endTimestamp = durationToFfmpegTimestamp(endTime)

            // Calculate trimmed duration
            val duration = calculateDuration(startTime, endTime)

            // Build FFmpeg command with optional audio mixing
            val volumeFilter = firstClip.volume.coerceIn(0f, 2f) * 100

            val command = if (audioFile != null && !audioFile.isEmpty()) {
                "-ss $startTimestamp -i \"$inputFile\" -i \"$audioFile\" -t $duration -c copy -filter_complex \"[0:a][1:a]amix=inputs=2:duration=longest:gain0=1:gain1=1\" -vol ${volumeFilter.roundToInt()} \"${outputFile.absolutePath}\""
            } else {
                "-ss $startTimestamp -i \"$inputFile\" -t $duration -c copy -vol ${volumeFilter.roundToInt()} \"${outputFile.absolutePath}\""
            }

            FFmpegKit.run(command) { returnCode ->
                if (returnCode == 0) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        exportStatus = "Exported successfully"
                    )
                    Toast.makeText(
                        applicationContext!!,
                        "Export saved to ${outputFile.absolutePath}",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                    val output = FFmpegKitConfig.getLastOutput
                    val error = FFmpegKitConfig.getLastError
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportError = "FFmpeg error: $error"
                    )
                    Toast.makeText(
                        applicationContext!!,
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