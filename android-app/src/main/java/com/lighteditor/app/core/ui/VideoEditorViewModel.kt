package com.lighteditor.app.core.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.lighteditor.app.core.FilterManager
import com.lighteditor.app.core.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import kotlin.math.roundToInt

/**
 * Single ViewModel driving the editor on every platform.
 * Holds project/timeline state, effect presets and export settings, and runs
 * FFmpeg operations through FFmpegKit.
 */
class VideoEditorViewModel(
    private val importVideoLauncher: ActivityResultLauncher<Array<String>>,
    private val applicationContext: Context
) : ViewModel() {

    // ---------------- UI state ----------------

    data class UiState(
        val isImporting: Boolean = false,
        val isExporting: Boolean = false,
        val exportProgress: Float = 0f,
        val exportError: String? = null,
        val showingExportDialog: Boolean = false,
        val selectedTransitionType: TransitionType = TransitionType.FADE,
        val selectedPreset: TextPreset? = null,
        val textContent: String = "",
        val textFontSize: Float = 24f,
        val textColor: Int = 0xFFFFFFFF.toInt(),
        val statusMessage: String? = null
    ) {
        companion object {
            val INITIAL = UiState()
        }
    }

    private val _uiState = MutableStateFlow(UiState.INITIAL)
    val uiState: Flow<UiState> = _uiState.asFlow()

    // ---------------- Project / timeline ----------------

    private val _project = MutableStateFlow(Project())
    val project: Flow<Project> = _project.asFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: Flow<String?> = _selectedClipId.asFlow()

    private val _importedUri = MutableStateFlow<android.net.Uri?>(null)
    val importedUri: Flow<android.net.Uri?> = _importedUri.asFlow()

    private val _trimOperations = MutableStateFlow<Map<String, Pair<Duration, Duration>>>(emptyMap())
    val trimOperations: Flow<Map<String, Pair<Duration, Duration>>> = _trimOperations.asFlow()

    private val _keyframeOperations = MutableStateFlow<Map<String, List<Keyframe>>>(emptyMap())
    val keyframeOperations: Flow<Map<String, List<Keyframe>>> = _keyframeOperations.asFlow()

    // ---------------- Effect presets ----------------

    private val _chromaKeyPresets = MutableStateFlow(
        listOf(
            ChromaKeyPreset(name = "Green Screen", color = 0xFF00FF, tolerance = 0.45f),
            ChromaKeyPreset(name = "Blue Screen", color = 0xFFFF00, tolerance = 0.45f),
            ChromaKeyPreset(name = "Red Screen", color = 0xFF0000, tolerance = 0.45f)
        )
    )
    val chromaKeyPresets: Flow<List<ChromaKeyPreset>> = _chromaKeyPresets.asFlow()
    private val _activeChromaKey = MutableStateFlow<ChromaKeyPreset?>(null)
    val activeChromaKey: Flow<ChromaKeyPreset?> = _activeChromaKey.asFlow()

    private val _trackingPresets = MutableStateFlow(
        listOf(
            TrackingPreset(name = "Color Track", trackType = TrackType.COLOR, color = 0xFFFF00),
            TrackingPreset(name = "Face Track", trackType = TrackType.FACE),
            TrackingPreset(name = "Motion Track", trackType = TrackType.MOTION)
        )
    )
    val trackingPresets: Flow<List<TrackingPreset>> = _trackingPresets.asFlow()
    private val _activeTracking = MutableStateFlow<TrackingPreset?>(null)
    val activeTracking: Flow<TrackingPreset?> = _activeTracking.asFlow()

    private val _speedCurves = MutableStateFlow(
        mapOf(
            "default" to SpeedCurve(
                name = "Default",
                points = mutableListOf(SpeedPoint(time = 0.0, value = 1.0f), SpeedPoint(time = 1.0, value = 1.0f))
            ),
            "slow-mo" to SpeedCurve(
                name = "Slow Motion",
                points = mutableListOf(
                    SpeedPoint(time = 0.0, value = 0.5f),
                    SpeedPoint(time = 0.5, value = 0.5f),
                    SpeedPoint(time = 1.0, value = 0.5f)
                )
            ),
            "fast" to SpeedCurve(
                name = "Fast Forward",
                points = mutableListOf(
                    SpeedPoint(time = 0.0, value = 2.0f),
                    SpeedPoint(time = 0.5, value = 2.0f),
                    SpeedPoint(time = 1.0, value = 2.0f)
                )
            )
        )
    )
    val speedCurves: Flow<Map<String, SpeedCurve>> = _speedCurves.asFlow()
    private val _activeSpeedCurve = MutableStateFlow<SpeedCurve?>(null)
    val activeSpeedCurve: Flow<SpeedCurve?> = _activeSpeedCurve.asFlow()

    private val _colorGradingWheels = MutableStateFlow(
        mapOf(
            "shadows" to ColorGradingWheel(name = "Shadows", category = ColorGradingCategory.SHADOWS),
            "midtones" to ColorGradingWheel(name = "Midtones", category = ColorGradingCategory.MIDTONES),
            "highlights" to ColorGradingWheel(name = "Highlights", category = ColorGradingCategory.HIGHLIGHTS),
            "saturation" to ColorGradingWheel(name = "Saturation", category = ColorGradingCategory.SATURATION),
            "temperature" to ColorGradingWheel(name = "Temperature", category = ColorGradingCategory.TEMPERATURE),
            "tint" to ColorGradingWheel(name = "Tint", category = ColorGradingCategory.TINT)
        )
    )
    val colorGradingWheels: Flow<Map<String, ColorGradingWheel>> = _colorGradingWheels.asFlow()
    private val _activeColorGrading = MutableStateFlow<ColorGradingWheel?>(null)
    val activeColorGrading: Flow<ColorGradingWheel?> = _activeColorGrading.asFlow()

    private val _audioEffects = MutableStateFlow(
        mapOf(
            "compressor" to AudioEffectPreset(
                name = "Compressor", effectType = EffectType.COMPRESSOR,
                parameters = mapOf("threshold" to 0.5f, "ratio" to 3.0f, "attack" to 0.001f, "release" to 0.1f)
            ),
            "noise-gate" to AudioEffectPreset(
                name = "Noise Gate", effectType = EffectType.NOISE_GATE,
                parameters = mapOf("threshold" to 0.3f, "reduction" to 20.0f, "attack" to 0.001f, "release" to 0.1f)
            ),
            "reverb" to AudioEffectPreset(
                name = "Reverb", effectType = EffectType.REVERB,
                parameters = mapOf("room_size" to 0.5f, "wet_level" to 0.3f, "dry_level" to 0.7f, "decay_time" to 1.5f)
            ),
            "equalizer" to AudioEffectPreset(
                name = "Equalizer", effectType = EffectType.EQUALIZER,
                parameters = mapOf(
                    "band1_gain" to 0.0f, "band1_freq" to 100.0f,
                    "band2_gain" to 0.0f, "band2_freq" to 1000.0f,
                    "band3_gain" to 0.0f, "band3_freq" to 4000.0f
                )
            ),
            "limiter" to AudioEffectPreset(
                name = "Limiter", effectType = EffectType.LIMITER,
                parameters = mapOf("threshold" to -0.5f, "ceiling" to -0.1f, "attack" to 0.001f, "release" to 0.01f)
            )
        )
    )
    val audioEffects: Flow<Map<String, AudioEffectPreset>> = _audioEffects.asFlow()
    private val _activeAudioEffect = MutableStateFlow<AudioEffectPreset?>(null)
    val activeAudioEffect: Flow<AudioEffectPreset?> = _activeAudioEffect.asFlow()

    private val _stabilizationPresets = MutableStateFlow(
        listOf(
            StabilizationPreset(name = "Smooth Camera", stabilizationType = StabilizationType.SMOOTH_CAMERA, smoothness = 50.0f),
            StabilizationPreset(name = "Floor Footage", stabilizationType = StabilizationType.FLOOR, smoothness = 30.0f),
            StabilizationPreset(name = "Object Stabilization", stabilizationType = StabilizationType.OBJECT, smoothness = 70.0f)
        )
    )
    val stabilizationPresets: Flow<List<StabilizationPreset>> = _stabilizationPresets.asFlow()
    private val _activeStabilization = MutableStateFlow<StabilizationPreset?>(null)
    val activeStabilization: Flow<StabilizationPreset?> = _activeStabilization.asFlow()

    private val _pipPresets = MutableStateFlow(
        mapOf(
            "picture-in-picture" to PipPreset(name = "Picture-in-Picture", position = Pair(0.7f, 0.7f), scale = 0.5f),
            "corner-tl" to PipPreset(name = "Top-Left Corner", position = Pair(0.1f, 0.1f), scale = 0.4f, opacity = 0.9f),
            "corner-br" to PipPreset(name = "Bottom-Right Corner", position = Pair(0.9f, 0.9f), scale = 0.4f, opacity = 0.9f)
        )
    )
    val pipPresets: Flow<Map<String, PipPreset>> = _pipPresets.asFlow()
    private val _activePip = MutableStateFlow<PipPreset?>(null)
    val activePip: Flow<PipPreset?> = _activePip.asFlow()

    private val _lutPresets = MutableStateFlow(
        mapOf(
            "default" to LutPreset(name = "Default", category = LutCategory.COLOR, sortKey = 1),
            "cinematic" to LutPreset(name = "Cinematic", category = LutCategory.CINEMATIC, sortKey = 2),
            "vintage" to LutPreset(name = "Vintage", category = LutCategory.VINTAGE, sortKey = 3),
            "bw" to LutPreset(name = "Black & White", category = LutCategory.BW, sortKey = 4),
            "portrait" to LutPreset(name = "Portrait", category = LutCategory.PORTRAIT, sortKey = 5),
            "log" to LutPreset(name = "Log to Rec.709", category = LutCategory.LOG, sortKey = 6)
        )
    )
    val lutPresets: Flow<Map<String, LutPreset>> = _lutPresets.asFlow()
    private val _activeLut = MutableStateFlow<LutPreset?>(null)
    val activeLut: Flow<LutPreset?> = _activeLut.asFlow()

    // ---------------- Filters ----------------

    private val filterManager = FilterManager(applicationContext)
    val filterPresets: List<FilterPreset> = filterManager.defaultCatalog
    private val _downloadedFilters = MutableStateFlow<List<FilterPreset>>(emptyList())
    val downloadedFilters: Flow<List<FilterPreset>> = _downloadedFilters.asFlow()
    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: Flow<Boolean> = _isDownloading.asFlow()
    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: Flow<Float> = _downloadProgress.asFlow()

    private val _mode = MutableStateFlow(FilterManager.ModeState())
    val mode: Flow<FilterManager.ModeState> = _mode.asFlow()

    // ---------------- Export settings ----------------

    private val _exportSettings = MutableStateFlow(ExportSettings.DEFAULT_1080P60)
    val exportSettings: Flow<ExportSettings> = _exportSettings.asFlow()

    // ---------------- Import ----------------

    fun importVideo() {
        _uiState.value = _uiState.value.copy(isImporting = true)
        importVideoLauncher.launch(arrayOf("video/*"))
    }

    fun onImportResult(uri: android.net.Uri?) {
        _importedUri.value = uri
        _uiState.value = _uiState.value.copy(isImporting = false)
        if (uri == null) {
            toast("Video import cancelled")
            return
        }
        val newClip = Clip(
            videoPath = uri.toString(),
            startTime = Duration.ZERO,
            endTime = Duration.ofSeconds(60),
            isSelected = true
        )
        val current = _project.value
        val tracks = current.tracks.toMutableList()
        if (tracks.isEmpty()) tracks.add(Track(kind = TrackKind.VIDEO))
        tracks[0] = tracks[0].copy(clips = (tracks[0].clips + newClip).toMutableList())
        _project.value = current.copy(tracks = tracks)
        _selectedClipId.value = newClip.id
        toast("Video imported")
    }

    // ---------------- Timeline ----------------

    fun addTrack(kind: TrackKind) {
        val current = _project.value
        _project.value = current.copy(tracks = (current.tracks + Track(kind = kind)).toMutableList())
    }

    fun removeTrack(index: Int) {
        val current = _project.value
        if (index !in current.tracks.indices) return
        _project.value = current.copy(tracks = current.tracks.toMutableList().also { it.removeAt(index) })
    }

    fun selectClip(trackIndex: Int, clipIndex: Int) {
        val clip = _project.value.tracks.getOrNull(trackIndex)?.clips?.getOrNull(clipIndex) ?: return
        _selectedClipId.value = clip.id
        updateClip(clip.id) { it.copy(isSelected = true) }
    }

    fun deselectClip() {
        _selectedClipId.value?.let { id -> updateClip(id) { it.copy(isSelected = false) } }
        _selectedClipId.value = null
    }

    fun trimClipStart(clipId: String, newStart: Duration) {
        updateClip(clipId) { clip ->
            val maxStart = (clip.endTime - Duration.ofSeconds(1)).coerceAtLeast(Duration.ZERO)
            clip.copy(startTime = newStart.coerceIn(Duration.ZERO, maxStart))
        }?.let { updated ->
            _trimOperations.value = _trimOperations.value + (clipId to (updated.startTime to updated.endTime))
        }
    }

    fun trimClipEnd(clipId: String, newEnd: Duration) {
        updateClip(clipId) { clip ->
            val minEnd = clip.startTime + Duration.ofSeconds(1)
            clip.copy(endTime = newEnd.coerceAtLeast(minEnd))
        }?.let { updated ->
            _trimOperations.value = _trimOperations.value + (clipId to (updated.startTime to updated.endTime))
        }
    }

    fun setClipVolume(clipId: String, volume: Float) {
        updateClip(clipId) { it.copy(volume = volume.coerceIn(0f, 2f)) }
    }

    fun addKeyframe(clipId: String, property: KeyframeProperty, time: Double, value: Float) {
        val updated = updateClip(clipId) { clip ->
            val others = clip.keyframes.filterNot { it.property == property && it.time == time }
            clip.copy(keyframes = (others + Keyframe(property = property, time = time, value = value))
                .sortedBy { it.time }.toMutableList())
        } ?: return
        _keyframeOperations.value = _keyframeOperations.value + (clipId to updated.keyframes.toList())
    }

    // ---------------- Speed ----------------

    fun setSpeed(speed: Float) {
        val clipId = _selectedClipId.value ?: return toast("Select a clip first")
        updateClip(clipId) { it.copy(speed = speed.coerceIn(0.1f, 16f)) }
    }

    fun applySpeedCurve(curveId: String) {
        val curve = _speedCurves.value[curveId] ?: return
        val clipId = _selectedClipId.value ?: return toast("Select a clip first")
        val speed = curve.points.lastOrNull()?.value ?: 1.0f
        updateClip(clipId) { it.copy(speedCurve = curve, speed = speed.coerceIn(0.1f, 16f)) }
        _activeSpeedCurve.value = curve
    }

    // ---------------- Effects ----------------

    fun applyChromaKey() {
        val key = _activeChromaKey.value ?: return toast("Choose a chroma key preset first")
        processSelectedClip("chroma_keyed", markClip = { it.copy(chromaKey = key) }) { clip, out ->
            val colorHex = (key.color and 0xFFFFFF).toString(16).padStart(6, '0')
            val invert = if (key.inversion) ":invert=1" else ""
            "-y -i \"${clip.videoPath}\" -vf \"chromakey=0x$colorHex:${key.tolerance}:${key.softness}$invert\" -c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyTracking() {
        val preset = _activeTracking.value ?: return toast("Choose a tracking preset first")
        processSelectedClip("tracked", markClip = { it.copy(tracking = preset) }) { clip, out ->
            // Approximations with standard FFmpeg filters (no proprietary tracker):
            //  COLOR  -> colorkey isolates the chosen colour
            //  FACE   -> scene-change detection highlights frames with new subjects
            //  MOTION -> deshake estimates and compensates camera motion
            val vf = when (preset.trackType) {
                TrackType.COLOR -> {
                    val hex = (preset.color and 0xFFFFFF).toString(16).padStart(6, '0')
                    "colorkey=0x$hex:0.30:0.10"
                }
                TrackType.FACE -> "select='gt(scene,0.35)',setpts=N/FRAME_RATE/TB"
                TrackType.MOTION -> "deshake=rx=32:ry=32"
                TrackType.CUSTOM -> "drawbox=x=0:y=0:w=iw/4:h=ih/4:color=yellow@0.5:t=2"
            }
            "-y -i \"${clip.videoPath}\" -vf \"$vf\" -c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyAudioEffect(effectId: String) {
        val effect = _audioEffects.value[effectId] ?: return
        val clipId = _selectedClipId.value ?: return toast("Select a clip first")
        updateClip(clipId) { it.copy(audioEffects = (it.audioEffects + effect).toMutableList()) }
        _activeAudioEffect.value = effect
        toast("Audio effect '${effect.name}' added to clip")
    }

    fun applyPiP() {
        val pip = _activePip.value ?: return toast("Choose a PiP preset first")
        processSelectedClip("pip", markClip = { it.copy(pip = pip) }) { clip, out ->
            val width = 1920
            val height = 1080
            val x = (pip.position.first * width).roundToInt().coerceAtLeast(0)
            val y = (pip.position.second * height).roundToInt().coerceAtLeast(0)
            val overlay = "overlay=x=$x:y=$y:alpha=${pip.opacity.coerceIn(0f, 1f)}"
            "-y -i \"${clip.videoPath}\" -i \"${clip.videoPath}\" " +
                "-filter_complex \"[1:v]scale=iw*${pip.scale.coerceIn(0.1f, 1f)}:-1[pip];[0:v][pip]$overlay\" " +
                "-c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyLut() {
        val lut = _activeLut.value ?: return toast("Choose a LUT first")
        processSelectedClip("lut_applied", markClip = { it.copy(lut = lut) }) { clip, out ->
            val vf = when (lut.category) {
                LutCategory.COLOR -> "eq=saturation=1.1:contrast=1.05"
                LutCategory.VINTAGE -> "curves=vintage,eq=saturation=0.8"
                LutCategory.BW -> "hue=s=0"
                LutCategory.PORTRAIT -> "unsharp=5:5:0.8,eq=saturation=1.05"
                LutCategory.CINEMATIC -> "colorbalance=rs=-0.1:bm=0.1:rh=0.05:bh=-0.05,eq=saturation=0.9"
                LutCategory.LOG -> "lutrgb=r='val*0.9+16':g='val*0.95+8':b='val*1.0'"
                LutCategory.ARTISTIC -> "colorbalance=rs=0.08:gm=0.05,eq=saturation=0.85"
                LutCategory.CORRECTION -> "eq=contrast=1.02:saturation=1.02"
            }
            "-y -i \"${clip.videoPath}\" -vf \"$vf\" -c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyColorGrading() {
        val wheel = _activeColorGrading.value ?: return toast("Choose a grading wheel first")
        processSelectedClip("graded", markClip = { it.copy(colorGrading = wheel) }) { clip, out ->
            val parts = mutableListOf<String>()
            val rs = (wheel.shadows * 0.3f).coerceIn(-1f, 1f)
            val gm = (wheel.midtones * 0.3f).coerceIn(-1f, 1f)
            val bh = (wheel.highlights * 0.3f).coerceIn(-1f, 1f)
            if (rs != 0f || gm != 0f || bh != 0f) {
                parts.add("colorbalance=rs=$rs:gm=$gm:bh=$bh")
            }
            if (wheel.saturation != 0f) parts.add("eq=saturation=${(1f + wheel.saturation).coerceIn(0f, 3f)}")
            if (wheel.contrast != 0f) parts.add("eq=contrast=${(1f + wheel.contrast).coerceIn(0.1f, 2f)}")
            if (wheel.temperature != 0f) {
                val kelvin = (5500 + wheel.temperature * 2500).roundToInt().coerceIn(1000, 40000)
                parts.add("colortemperature=temperature=$kelvin")
            }
            if (wheel.tint != 0f) parts.add("colorbalance=gm=${wheel.tint.coerceIn(-1f, 1f)}")
            val vf = if (parts.isEmpty()) "null" else parts.joinToString(",")
            "-y -i \"${clip.videoPath}\" -vf \"$vf\" -c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyStabilization() {
        val preset = _activeStabilization.value ?: return toast("Choose a stabilization preset first")
        processSelectedClip("stabilized", markClip = { it.copy(stabilization = preset) }) { clip, out ->
            // deshake is a single-pass, always-available stabilizer. The vidstab
            // two-pass filter needs a temp transforms file and libvidstab.
            val rx = (preset.smoothness.coerceIn(0f, 100f) * 0.64f).roundToInt().coerceAtLeast(16)
            "-y -i \"${clip.videoPath}\" -vf \"deshake=rx=$rx:ry=$rx:edge=mirror\" -c:a copy \"${out.absolutePath}\""
        }
    }

    fun applyFilter(presetId: String) {
        val filter = filterManager.getFilter(presetId) ?: return toast("Filter not found")
        processSelectedClip("filtered", markClip = { it }) { clip, out ->
            val chain = filterManager.buildFilterChain(filter)
            "-y -i \"${clip.videoPath}\" $chain -c:a copy \"${out.absolutePath}\""
        }
    }

    fun downloadFilter(presetId: String) {
        val preset = filterPresets.find { it.id == presetId } ?: return
        viewModelScope.launch {
            _isDownloading.value = true
            _downloadProgress.value = 0f
            val updated = filterManager.downloadFilter(preset) { p -> _downloadProgress.value = p }
            _downloadedFilters.value = (_downloadedFilters.value.filterNot { it.id == updated.id } + updated)
            _isDownloading.value = false
        }
    }

    // ---------------- Text & transitions ----------------

    fun setSelectedTransitionType(type: TransitionType) {
        _uiState.value = _uiState.value.copy(selectedTransitionType = type)
    }

    fun applyTransition(durationMs: Long = 500) {
        val clipId = _selectedClipId.value ?: return toast("Select a clip first")
        val type = _uiState.value.selectedTransitionType
        updateClip(clipId) {
            it.copy(transition = TransitionEffect(transitionType = type, duration = Duration.ofMillis(durationMs)))
        }
        toast("${type.displayName} transition applied")
    }

    fun setSelectedPreset(preset: TextPreset?) {
        _uiState.value = _uiState.value.copy(
            selectedPreset = preset,
            textFontSize = preset?.fontSize ?: _uiState.value.textFontSize,
            textColor = preset?.color ?: _uiState.value.textColor
        )
    }

    fun setTextContent(text: String) {
        _uiState.value = _uiState.value.copy(textContent = text)
    }

    fun setTextFontSize(size: Float) {
        _uiState.value = _uiState.value.copy(textFontSize = size.coerceIn(8f, 96f))
    }

    fun setTextColor(color: Int) {
        _uiState.value = _uiState.value.copy(textColor = color)
    }

    fun applyTextOverlay() {
        val clipId = _selectedClipId.value ?: return toast("Select a clip first")
        val state = _uiState.value
        val overlay = TextOverlayEffect(
            text = state.textContent.ifBlank { "Text" },
            fontSize = state.textFontSize,
            color = state.textColor,
            animation = state.selectedPreset?.animation ?: TextAnimation.NONE
        )
        updateClip(clipId) { it.copy(textOverlays = (it.textOverlays + overlay).toMutableList()) }
        toast("Text overlay '${overlay.text}' applied")
    }

    // ---------------- Export settings ----------------

    fun updateExportSettings(transform: (ExportSettings) -> ExportSettings) {
        _exportSettings.value = transform(_exportSettings.value)
    }

    fun setExportResolution(resolution: ExportResolution) = updateExportSettings { it.copy(resolution = resolution) }
    fun setExportOrientation(orientation: ExportOrientation) = updateExportSettings { it.copy(orientation = orientation) }
    fun setExportFrameRate(frameRate: ExportFrameRate) = updateExportSettings { it.copy(frameRate = frameRate) }
    fun setExportCodec(codec: VideoCodec) = updateExportSettings { it.copy(codec = codec) }
    fun setExportBitDepth(bitDepth: BitDepth) = updateExportSettings { it.copy(bitDepth = bitDepth) }
    fun setExportBitrate(mode: BitrateMode, mbps: Int, crf: Int) =
        updateExportSettings { it.copy(bitrateMode = mode, bitrateMbps = mbps.coerceIn(1, 500), crf = crf.coerceIn(0, 51)) }
    fun setOpticalFlow(mode: OpticalFlowMode, slowMotionFactor: Float = 1.0f) =
        updateExportSettings { it.copy(opticalFlow = mode, slowMotionFactor = slowMotionFactor.coerceIn(0.05f, 8f)) }
    fun applyExportPreset(presetName: String) {
        ExportSettings.PRESETS[presetName]?.let { _exportSettings.value = it }
    }

    fun showExportDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showingExportDialog = show)
    }

    // ---------------- Export ----------------

    fun exportProject() {
        if (_uiState.value.isExporting) return
        val project = _project.value
        val videoTrack = project.tracks.firstOrNull { it.kind == TrackKind.VIDEO }
        val firstClip = videoTrack?.clips?.firstOrNull()
        val inputFile = firstClip?.videoPath
        if (firstClip == null || inputFile.isNullOrEmpty()) {
            _uiState.value = _uiState.value.copy(exportError = "No video clips to export")
            toast("No video clips to export")
            return
        }

        val settings = _exportSettings.value
        val trimmed = _trimOperations.value[firstClip.id]
        val start = trimmed?.first ?: firstClip.startTime
        val end = trimmed?.second ?: firstClip.endTime
        val durationSec = (end - start).seconds.coerceAtLeast(0)

        val outputDir = applicationContext.getExternalFilesDir(null) ?: applicationContext.filesDir
        outputDir.mkdirs()
        val outputFile = File(
            outputDir,
            "light-editor-${settings.outWidth}x${settings.outHeight}-${settings.frameRate.fps}fps.${settings.fileExtension}"
        )

        val command = buildExportCommand(
            inputPath = inputFile,
            outputPath = outputFile.absolutePath,
            startSec = start.seconds,
            durationSec = durationSec,
            volume = firstClip.volume.coerceIn(0f, 2f),
            s = settings
        )

        _uiState.value = _uiState.value.copy(isExporting = true, exportProgress = 0f, exportError = null)
        FFmpegKit.executeAsync(command) { session ->
            val success = ReturnCode.isSuccess(session.returnCode)
            postToMain {
                _uiState.value = if (success) {
                    _uiState.value.copy(isExporting = false, exportProgress = 1f)
                } else {
                    _uiState.value.copy(
                        isExporting = false,
                        exportError = session.failStackTrace ?: session.output?.take(300) ?: "Unknown FFmpeg error"
                    )
                }
                if (success) toast("Exported: ${outputFile.absolutePath}") else toast("Export failed")
            }
        }
    }

    // ---------------- Helpers ----------------

    private fun updateClip(clipId: String, transform: (Clip) -> Clip): Clip? {
        val current = _project.value
        var found: Clip? = null
        val tracks = current.tracks.map { track ->
            val index = track.clips.indexOfFirst { it.id == clipId }
            if (index < 0) track
            else {
                val updated = transform(track.clips[index])
                found = updated
                track.copy(clips = track.clips.toMutableList().also { it[index] = updated })
            }
        }.toMutableList()
        if (found != null) _project.value = current.copy(tracks = tracks)
        return found
    }

    private fun processSelectedClip(
        outputSuffix: String,
        markClip: (Clip) -> Clip,
        buildCommand: (Clip, File) -> String
    ) {
        val clip = selectedClip() ?: return toast("Select a clip first")
        val input = clip.videoPath ?: return toast("Selected clip has no video file")
        val outputDir = applicationContext.getExternalFilesDir(null) ?: applicationContext.filesDir
        outputDir.mkdirs()
        val outputFile = File(outputDir, "${outputSuffix}_${clip.id}.mp4")
        val command = buildCommand(clip.copy(videoPath = input), outputFile)
        runFfmpeg(command) {
            appendProcessedClip(markClip(clip), outputFile.absolutePath)
        }
    }

    private fun selectedClip(): Clip? {
        val id = _selectedClipId.value ?: return null
        return _project.value.tracks.flatMap { it.clips }.firstOrNull { it.id == id }
    }

    private fun appendProcessedClip(source: Clip, path: String) {
        val current = _project.value
        val tracks = current.tracks.toMutableList()
        if (tracks.isEmpty()) tracks.add(Track(kind = TrackKind.VIDEO))
        val newClip = source.copy(videoPath = path, isSelected = true)
        tracks[0] = tracks[0].copy(clips = (tracks[0].clips + newClip).toMutableList())
        _project.value = current.copy(tracks = tracks)
        _selectedClipId.value = newClip.id
    }

    /** Runs an FFmpeg command; [onSuccess] runs on the main thread when FFmpeg succeeded. */
    private fun runFfmpeg(command: String, onSuccess: () -> Unit) {
        FFmpegKit.executeAsync(command) { session ->
            val success = ReturnCode.isSuccess(session.returnCode)
            val error = session.failStackTrace ?: session.output?.take(300)
            postToMain {
                if (success) {
                    onSuccess()
                    toast("Done")
                } else {
                    toast("FFmpeg failed: ${error ?: "unknown error"}")
                }
            }
        }
    }

    private fun postToMain(block: () -> Unit) {
        Handler(Looper.getMainLooper()).post { block() }
    }

    private fun toast(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    }
}
