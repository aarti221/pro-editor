package com.lighteditor.app.core.ui

import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.Track
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.Effect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.viewModelScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

class VideoEditorViewModel : ViewModel() {

    // Project state
    private val _project = MutableStateFlow(Project())
    val project: Flow<Project> = _project.asFlow()

    // UI state
    private val _uiState = MutableStateFlow(UiState.INITIAL)
    val uiState: Flow<UiState> = _uiState.asFlow()

    // Current selection
    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: Flow<String?> = _selectedClipId.asFlow()

    init {
        viewModelScope.launch {
            // Initialize with default project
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
    fun importVideo(path: String) {
        viewModelScope.launch {
            // TODO: Implement video import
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

    // Export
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