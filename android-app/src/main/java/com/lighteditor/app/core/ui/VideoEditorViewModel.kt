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

    // Chroma key management
    private val _chromaKeyPresets = MutableStateFlow<List<ChromaKeyPreset>>(emptyList())
    val chromaKeyPresets: Flow<List<ChromaKeyPreset>> = _chromaKeyPresets.asFlow()
    private val _activeChromaKey: MutableStateFlow<ChromaKeyPreset?> = MutableStateFlow(null)
    val activeChromaKey: Flow<ChromaKeyPreset?> = _activeChromaKey.asFlow()

    // Tracking management
    private val _trackingPresets = MutableStateFlow<List<TrackingPreset>>(emptyList())
    val trackingPresets: Flow<List<TrackingPreset>> = _trackingPresets.asFlow()
    private val _activeTracking: MutableStateFlow<TrackingPreset?> = MutableStateFlow(null)
    val activeTracking: Flow<TrackingPreset?> = _activeTracking.asFlow()

    // Speed curve management
    private val _speedCurves = MutableStateFlow<Map<String, SpeedCurve>>(emptyMap())
    val speedCurves: Flow<Map<String, SpeedCurve>> = _speedCurves.asFlow()
    private val _activeSpeedCurve: MutableStateFlow<SpeedCurve?> = MutableStateFlow(null)
    val activeSpeedCurve: Flow<SpeedCurve?> = _activeSpeedCurve.asFlow()

    // Color grading management
    private val _colorGradingWheels = MutableStateFlow<Map<String, ColorGradingWheel>>(emptyMap())
    val colorGradingWheels: Flow<Map<String, ColorGradingWheel>> = _colorGradingWheels.asFlow()
    private val _activeColorGrading: MutableStateFlow<ColorGradingWheel?> = MutableStateFlow(null)
    val activeColorGrading: Flow<ColorGradingWheel?> = _activeColorGrading.asFlow()

    // Audio effects management
    private val _audioEffects = MutableStateFlow<Map<String, AudioEffectPreset>>(emptyMap())
    val audioEffects: Flow<Map<String, AudioEffectPreset>> = _audioEffects.asFlow()
    private val _activeAudioEffect: MutableStateFlow<AudioEffectPreset?> = MutableStateFlow(null)
    val activeAudioEffect: Flow<AudioEffectPreset?> = _activeAudioEffect.asFlow()

    // Stabilization management
    private val _stabilizationPresets = MutableStateFlow<List<StabilizationPreset>>(emptyList())
    val stabilizationPresets: Flow<List<StabilizationPreset>> = _stabilizationPresets.asFlow()
    private val _activeStabilization: MutableStateFlow<StabilizationPreset?> = MutableStateFlow(null)
    val activeStabilization: Flow<StabilizationPreset?> = _activeStabilization.asFlow()

    // Picture-in-Picture management
    private val _pipPresets = MutableStateFlow<Map<String, PipPreset>>(emptyMap())
    val pipPresets: Flow<Map<String, PipPreset>> = _pipPresets.asFlow()
    private val _activePip: MutableStateFlow<PipPreset?> = MutableStateFlow(null)
    val activePip: Flow<PipPreset?> = _activePip.asFlow()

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
            // Initialize with default chroma key presets
            _chromaKeyPresets.value = listOf(
                ChromaKeyPreset(name = "Green Screen", color = 0xFF00FF, tolerance = 0.45f),
                ChromaKeyPreset(name = "Blue Screen", color = 0xFFFF00, tolerance = 0.45f),
                ChromaKeyPreset(name = "Red Screen", color = 0xFF0000, tolerance = 0.45f)
            )
            // Initialize with default tracking presets
            _trackingPresets.value = listOf(
                TrackingPreset(name = "Color Track", trackType = TrackType.COLOR, color = 0xFFFF00),
                TrackingPreset(name = "Face Track", trackType = TrackType.FACE),
                TrackingPreset(name = "Motion Track", trackType = TrackType.MOTION)
            )
            // Initialize with default speed curves
            _speedCurves.value = mapOf(
                "default" to SpeedCurve(
                    name = "Default",
                    points = listOf(
                        SpeedPoint(time = 0.0, value = 1.0f),
                        SpeedPoint(time = 1.0, value = 1.0f)
                    )
                ),
                "slow-mo" to SpeedCurve(
                    name = "Slow Motion",
                    points = listOf(
                        SpeedPoint(time = 0.0, value = 0.5f),
                        SpeedPoint(time = 0.5, value = 0.5f),
                        SpeedPoint(time = 1.0, value = 0.5f)
                    )
                ),
                "fast" to SpeedCurve(
                    name = "Fast Forward",
                    points = listOf(
                        SpeedPoint(time = 0.0, value = 2.0f),
                        SpeedPoint(time = 0.5, value = 2.0f),
                        SpeedPoint(time = 1.0, value = 2.0f)
                    )
                )
            )
            // Initialize with default color grading wheels
            _colorGradingWheels.value = mapOf(
                "shadows" to ColorGradingWheel(
                    name = "Shadows",
                    category = ColorGradingCategory.SHADOWS,
                    shadows = 0.0f
                ),
                "midtones" to ColorGradingWheel(
                    name = "Midtones",
                    category = ColorGradingCategory.MIDTONES,
                    midtones = 0.0f
                ),
                "highlights" to ColorGradingWheel(
                    name = "Highlights",
                    category = ColorGradingCategory.HIGHLIGHTS,
                    highlights = 0.0f
                ),
                "saturation" to ColorGradingWheel(
                    name = "Saturation",
                    category = ColorGradingCategory.SATURATION,
                    saturation = 0.0f
                ),
                "temperature" to ColorGradingWheel(
                    name = "Temperature",
                    category = ColorGradingCategory.TEMPERATURE,
                    temperature = 0.0f
                ),
                "tint" to ColorGradingWheel(
                    name = "Tint",
                    category = ColorGradingCategory.TINT,
                    tint = 0.0f
                )
            )
            // Initialize with default audio effects
            _audioEffects.value = mapOf(
                "compressor" to AudioEffectPreset(
                    name = "Compressor",
                    effectType = EffectType.COMPRESSOR,
                    parameters = mapOf(
                        "threshold" to 0.5f,
                        "ratio" to 3.0f,
                        "attack" to 0.001f,
                        "release" to 0.1f
                    )
                ),
                "noise-gate" to AudioEffectPreset(
                    name = "Noise Gate",
                    effectType = EffectType.NOISE_GATE,
                    parameters = mapOf(
                        "threshold" to 0.3f,
                        "reduction" to 20.0f,
                        "attack" to 0.001f,
                        "release" to 0.1f
                    )
                ),
                "reverb" to AudioEffectPreset(
                    name = "Reverb",
                    effectType = EffectType.REVERB,
                    parameters = mapOf(
                        "room_size" to 0.5f,
                        "wet_level" to 0.3f,
                        "dry_level" to 0.7f,
                        "decay_time" to 1.5f
                    )
                ),
                "equalizer" to AudioEffectPreset(
                    name = "Equalizer",
                    effectType = EffectType.EQUALIZER,
                    parameters = mapOf(
                        "band1_gain" to 0.0f,
                        "band1_freq" to 100.0f,
                        "band2_gain" to 0.0f,
                        "band2_freq" to 1000.0f,
                        "band3_gain" to 0.0f,
                        "band3_freq" to 4000.0f
                    )
                ),
                "limiter" to AudioEffectPreset(
                    name = "Limiter",
                    effectType = EffectType.LIMITER,
                    parameters = mapOf(
                        "threshold" to -0.5f,
                        "ceiling" to -0.1f,
                        "attack" to 0.001f,
                        "release" to 0.01f
                    )
                )
            )
            // Initialize with default stabilization presets
            _stabilizationPresets.value = listOf(
                StabilizationPreset(name = "Smooth Camera", stabilizationType = StabilizationType.SMOOTH_CAMERA, smoothness = 50.0f),
                StabilizationPreset(name = "Floor Footage", stabilizationType = StabilizationType.FLOOR, smoothness = 30.0f),
                StabilizationPreset(name = "Object Stabilization", stabilizationType = StabilizationType.OBJECT, smoothness = 70.0f)
            )
            // Initialize with default PiP presets
            _pipPresets.value = mapOf(
                "picture-in-picture" to PipPreset(
                    name = "Picture-in-Picture",
                    position = Pair(0.7f, 0.7f),
                    scale = 0.5f,
                    opacity = 1.0f
                ),
                "corner-tl" to PipPreset(
                    name = "Top-Left Corner",
                    position = Pair(0.1f, 0.1f),
                    scale = 0.4f,
                    opacity = 0.9f
                ),
                "corner-br" to PipPreset(
                    name = "Bottom-Right Corner",
                    position = Pair(0.9f, 0.9f),
                    scale = 0.4f,
                    opacity = 0.9f
                )
            )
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

    // Chroma Key: Download presets
    fun downloadChromaKeyPreset(presetId: String) {
        viewModelScope.launch {
            isDownloading.value = true
            downloadError.value = null
            downloadProgress.value = 0f

            val preset = chromaKeyPresets.value.firstOrNull { it.id == presetId }!!
            _chromaKeyPresets.value = _chromaKeyPresets.value.map { it.id == presetId -> it.copy(isDownloaded = true, downloadProgress = 1f) } + chromaKeyPresets.value.filter { it.id != presetId }
            activeChromaKey.value = preset
            isDownloading.value = false
            downloadProgress.value = 1f
        }
    }

    // Chroma Key: Apply to selected clip
    fun applyChromaKey() {
        val clip = selectedClipId.value?.let { id ->
            project.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
        }

        if (clip == null || clip.videoPath == null) {
            Toast.makeText(
                applicationContext,
                "Select a clip first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val key = activeChromaKey.value!!
        val outputDir = File(applicationContext.externalFilesDir(null))
        outputDir.mkdirs()
        val outputFile = File(outputDir, "chroma_keyed_${clip.id}.mp4")

        val colorHex = key.color.toString(16).substring(2).padStart(6, '0')
        val filterString = "chromakey=0x$colorHex:tolerance=${key.tolerance}:softness=${key.softness}${if (key.inversion) ":invert=1" else ""}"

        val command = "-i \"${clip.videoPath}\" -vf \"$filterString\" -c copy \"${outputFile.absolutePath}\""

        FFmpegKit.run(command) { returnCode ->
            if (returnCode == 0) {
                var newTracks = mutableListOf(project.tracks)
                val firstTrack = newTracks[0]
                val keyedClip = Clip(
                    videoPath = outputFile.absolutePath,
                    startTime = clip.startTime,
                    endTime = clip.endTime,
                    isSelected: true,
                    chromaKey = key
                )
                firstTrack.clips.add(keyedClip)
                newTracks[0] = firstTrack

                _project.value = newTracks
                _selectedClipId.value = keyedClip.id

                Toast.makeText(
                    applicationContext,
                    "Chroma key applied successfully",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                val error = FFmpegKitConfig.getLastError
                Toast.makeText(
                    applicationContext,
                    "Chroma key failed: $error",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Tracking: Apply tracking to selected clip
    fun applyTracking() {
        val clip = selectedClipId.value?.let { id ->
            project.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
        }

        if (clip == null || clip.videoPath == null) {
            Toast.makeText(
                applicationContext,
                "Select a clip first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val key = activeTracking.value!!
        val outputDir = File(applicationContext.externalFilesDir(null))
        outputDir.mkdirs()
        val outputFile = File(outputDir, "tracked_${clip.id}.mp4")

        val trackerFilter = when (key.trackType) {
            TrackType.COLOR -> "color=${key.color.toString(16)}:tolerance=${key.tolerance}"
            TrackType.FACE -> "face=detect"
            TrackType.MOTION -> "select=motion_vectors"
            else -> ""
        }

        val command = "-i \"${clip.videoPath}\" -vf "$trackerFilter" -c copy -metadata track_data="${outputFile.absolutePath}" "${outputFile.absolutePath}""

        FFmpegKit.run(command) { returnCode ->
            if (returnCode == 0) {
                var newTracks = mutableListOf(project.tracks)
                val firstTrack = newTracks[0]
                val trackedClip = Clip(
                    videoPath = outputFile.absolutePath,
                    startTime = clip.startTime,
                    endTime = clip.endTime,
                    isSelected: true,
                    tracking = key
                )
                firstTrack.clips.add(trackedClip)
                newTracks[0] = firstTrack

                _project.value = newTracks
                _selectedClipId.value = trackedClip.id

                Toast.makeText(
                    applicationContext,
                    "Tracking data applied successfully",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                val error = FFmpegKitConfig.getLastError
                Toast.makeText(
                    applicationContext,
                    "Tracking failed: $error",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Audio Effects: Apply effect to clip
    fun applyAudioEffect(effectId: String) {
        val effect = _audioEffects.value[effectId]!!
        val clip = selectedClipId.value?.let { id ->
            project.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
        }

        if (clip == null || clip.videoPath == null) {
            Toast.makeText(
                applicationContext,
                "Select a clip first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Add effect to clip's audio effects list
        var newTracks = mutableListOf(project.tracks)
        val firstTrack = newTracks[0]
        var updatedEffects = mutableListOf(clip.audioEffects)
        updatedEffects.add(effect)
        firstTrack.clips = firstTrack.clips.map { it.copy(audioEffects = updatedEffects) }
        newTracks[0] = firstTrack

        _project.value = newTracks
        _selectedClipId.value = clip.id

        Toast.makeText(
            applicationContext,
            "Audio effect applied successfully",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Picture-in-Picture: Apply PiP to selected clip
    fun applyPiP() {
        val clip = selectedClipId.value?.let { id ->
            project.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
        }

        if (clip == null || clip.videoPath == null) {
            Toast.makeText(
                applicationContext,
                "Select a clip first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val pip = activePip.value!!
        val outputDir = File(applicationContext.externalFilesDir(null))
        outputDir.mkdirs()
        val outputFile = File(outputDir, "pip_${clip.id}.mp4")

        // Build FFmpeg PiP filter using the overlay filter
        // [main][pip]overlay=main_w*(1-opacity)+pip_w*x:main_h*(1-opacity)+pip_h*y
        // where x,y are the position normalized coordinates
        val x = pip.position.first * (firstClipVideoWidth() ?: 1080f)
        val y = pip.position.second * (firstClipVideoHeight() ?: 720f)
        val pipW = (firstClipVideoWidth() ?: 1080f) * pip.scale
        val pipH = (firstClipVideoHeight() ?: 720f) * pip.scale

        // Simplified overlay filter string
        val overlayFilter = "overlay=x=${x.toInt()}:y=${y.toInt()}:alpha=${pip.opacity}"

        val command = "-i \"${clip.videoPath}\" -i \"${clip.videoPath}\" -filter_complex "[0][1]$overlayFilter" -c copy \"${outputFile.absolutePath}\""

        FFmpegKit.run(command) { returnCode ->
            if (returnCode == 0) {
                var newTracks = mutableListOf(project.tracks)
                val firstTrack = newTracks[0]
                pipedClip = Clip(
                    videoPath = outputFile.absolutePath,
                    startTime = clip.startTime,
                    endTime = clip.endTime,
                    isSelected: true,
                    pip = pip
                )
                firstTrack.clips.add(pipedClip)
                newTracks[0] = firstTrack

                _project.value = newTracks
                _selectedClipId.value = pipedClip.id

                Toast.makeText(
                    applicationContext,
                    "PiP applied successfully",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                FFmpegKit.logLevel = FFmpegKitLogLevel.ERROR
                val error = FFmpegKitConfig.getLastError
                Toast.makeText(
                    applicationContext,
                    "PiP failed: $error",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Helper methods for PiP filter calculation
    private fun firstClipVideoWidth(): Float? {
        // Get width from first video track clip
        val videoTrack = project.tracks.firstOrNull { it.kind == Track.TrackKind.VIDEO }
        return videoTrack?.clips.firstOrNull()?.videoPath?.let { 
            // In real app, get width from video metadata
            1080f // placeholder
        }
    }

    private fun firstClipVideoHeight(): Float? {
        // Get height from first video track clip
        return null // placeholder
    }

    // Project actions (continued)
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
            var newTracks = mutableListOf(currentProject.tracks)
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

            // Build export command with all effects baked in
            val outputDir = File(applicationContext.externalFilesDir(null))
            outputDir.mkdirs()
            val outputFile = File(outputDir, "light-editor-output.mp4")

            // Check what effects are applied
            val hasPiP = firstClip.pip != null
            val hasStabilization = firstClip.stabilization != null
            val hasColorGrading = firstClip.colorGrading != null
            val hasAudioEffects = firstClip.audioEffects.isNotEmpty()

            if (hasPiP || hasStabilization || hasColorGrading || hasAudioEffects) {
                // Effects already applied - just copy
                val command = "-i \"$inputFile\" -t $duration -c copy -vol ${volumeFilter.roundToInt()} \"${outputFile.absolutePath}\""
                FFmpegKit.run(command) { returnCode ->
                    if (returnCode == 0) {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = 1f,
                            exportStatus = "Exported successfully"
                        )
                        Toast.makeText(
                            applicationContext,
                            "Export saved to ${outputFile.absolutePath}",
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
            } else {
                // Regular export
                val command = "-ss ${startTimestamp} -i \"$inputFile\" -t $duration -c copy -vol ${volumeFilter.roundToInt()} \"${outputFile.absolutePath}\""
                FFmpegKit.run(command) { returnCode ->
                    if (returnCode == 0) {
                        _uiState.value = _uiState.value.copy(
                            isExporting = false,
                            exportProgress = 1f,
                            exportStatus = "Exported successfully"
                        )
                        Toast.makeText(
                            applicationContext,
                            "Export saved to ${outputFile.absolutePath}",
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