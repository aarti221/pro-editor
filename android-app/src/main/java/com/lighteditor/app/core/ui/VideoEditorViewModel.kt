package com.lighteditor.app.core.ui

import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.Track
import com.lighteditor.app.core.models.Clip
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
                    // TODO: get context from application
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

    fun exportProject() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            // TODO: Implement export
            _uiState.value = _uiState.value.copy(isExporting = false)
        }
    }

    fun setExportError(error: String) {
        _uiState.value = _uiState.value.copy(exportError = error)
    }
}