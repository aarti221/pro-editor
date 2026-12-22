package com.lighteditor.app.core.ui

import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.viewModelScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import android.content.Context
import androidx.core.content.ContextCompat
import java.time.Duration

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

    // Trim operations
    private val _trimOperations = MutableStateFlow<Map<String, Pair<Duration, Duration>>>()
    val trimOperations: Flow<Map<String, Pair<Duration, Duration>>> = _trimOperations.asFlow()

    init {
        viewModelScope.launch {
            _project.value = Project()
        }
    }

    data class UiState(
        object INITIAL : UiState(),
        var isImporting: Boolean = false,
        var isExporting: Boolean = false,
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
                // Create a new clip from the imported video
                val newClip = Clip(
                    videoPath = uri.toString(),
                    startTime = java.time.Duration.ZERO,
                    endTime = java.time.Duration.ofSeconds(60), // default 60s trim
                    isSelected: true
                )

                // Add clip to first track (create track if needed)
                val currentProject = _project.value
                var newTracks = mutableListOf(currentProject.tracks)

                // Ensure at least one video track exists
                if (newTracks.isEmpty() || newTracks[0].kind != Track.TrackKind.VIDEO) {
                    newTracks.clear()
                    newTracks.add(Track(kind = Track.TrackKind.VIDEO))
                }

                // Add clip to first track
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

    // Trim operations
    fun trimClipStart(clipId: String, newStart: Duration) {
        viewModelScope.launch {
            val currentProject = _project.value
            var newTracks = mutableListOf(currentProject.tracks)

            for (track in newTracks) {
                for (i in 0 until track.clips.size) {
                    if (track.clips[i].id == clipId) {
                        // Ensure new start doesn't exceed current end time
                        val currentEnd = track.clips[i].endTime
                        val effectiveStart = newStart.coerceIn(Duration.ZERO, currentEnd - java.time.Duration.ofSeconds(1))

                        track.clips[i] = track.clips[i].copy(startTime = effectiveStart)
                        _trimOperations.value = _trimOperations.value + (
                            clipId to Pair(effectiveStart, track.clips[i].endTime)
                        )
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
                        val effectiveEnd = newEnd.coerceIn(currentStart.plus(java.time.Duration.ofSeconds(1)), currentProject.tracks.flatMap { it.clips.map { it.endTime } }.max()!!)

                        track.clips[i] = track.clips[i].copy(endTime = effectiveEnd)
                        _trimOperations.value = _trimOperations.value + (
                            clipId to Pair(track.clips[i].startTime, effectiveEnd)
                        )
                        break
                    }
                }
            }

            _project.value = currentProject.copy(tracks = newTracks)
        }
    }

    // Export
    fun exportProject() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)

            // Collect trim operations for FFmpeg/Media3 processing
            val ops = _trimOperations.value

            // TODO: Implement actual export using FFmpegKit or Media3 Transformer
            // For now, simulate export progress
            lifecycleScope.launch {
                var progress = 0.0f
                while (progress < 1.0 && isExporting) {
                    progress += 0.1f
                    _uiState.value = _uiState.value.copy(exportProgress = progress)
                    delay(200)
                }

                if (isExporting) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportProgress = 0f,
                        exportStatus = "Exported successfully"
                    )
                }
            }

            Toast.makeText(
                applicationContext!!,
                "Export completed",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun setExportError(error: String) {
        _uiState.value = _uiState.value.copy(exportError = error)
    }
}