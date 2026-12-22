package com.lighteditor.app.core.models

/** Output resolution, expressed as landscape dimensions; orientation is applied on top. */
enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    P480("480p", 854, 480),
    P720("720p", 1280, 720),
    P1080("1080p", 1920, 1080),
    P1440("1440p", 2560, 1440),
    P4K("4K", 3840, 2160),
    P8K("8K", 7680, 4320);

    /** Scaled dimensions for the chosen orientation (even sizes, required by yuv420p). */
    fun dimensions(orientation: ExportOrientation): Pair<Int, Int> {
        val (w, h) = when (orientation) {
            ExportOrientation.LANDSCAPE -> width to height
            ExportOrientation.PORTRAIT -> height to width
            ExportOrientation.SQUARE -> height to height
        }
        return (w and -2) to (h and -2)
    }
}

enum class ExportOrientation { LANDSCAPE, PORTRAIT, SQUARE }

enum class ExportFrameRate(val fps: Int) {
    FPS_24(24), FPS_25(25), FPS_30(30), FPS_50(50), FPS_60(60), FPS_120(120)
}

enum class VideoCodec(val ffmpegName: String, val extension: String) {
    H264("libx264", "mp4"),
    HEVC("libx265", "mp4"),
    VP9("libvpx-vp9", "webm"),
    AV1("libaom-av1", "mkv")
}

enum class BitDepth(val pixFmt8: String, val pixFmt10: String) {
    BIT_8("yuv420p", "yuv420p"),
    BIT_10("yuv420p10le", "yuv420p10le")
}

/** How the export bitrate is controlled. */
enum class BitrateMode {
    /** Constant target bitrate (-b:v with VBV limits). Fully predictable file size. */
    ABR,
    /** Constant quality (-crf); file size varies. Ignores bitrateMbps. */
    CRF
}

/**
 * Optical-flow frame interpolation applied before encoding.
 * OFF: plain fps conversion (frame drop/dup only).
 * MINTERPOLATE: FFmpeg motion-compensated interpolation (mci/aobmc) - true optical flow,
 *   best for slow-motion and fps up-conversion; slowest.
 * BLEND: frame-blend interpolation, fast, slight ghosting on fast motion.
 */
enum class OpticalFlowMode { OFF, MINTERPOLATE, BLEND }

data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.P1080,
    val orientation: ExportOrientation = ExportOrientation.LANDSCAPE,
    val frameRate: ExportFrameRate = ExportFrameRate.FPS_30,
    val codec: VideoCodec = VideoCodec.H264,
    val bitDepth: BitDepth = BitDepth.BIT_8,
    val bitrateMode: BitrateMode = BitrateMode.ABR,
    /** Target video bitrate in megabits per second (ABR mode). Coerced to 1..500. */
    val bitrateMbps: Int = 20,
    /** CRF quality 0 (lossless) .. 51 (worst). Used in CRF mode; default 18 = high quality. */
    val crf: Int = 18,
    val audioBitrateKbps: Int = 192,
    val opticalFlow: OpticalFlowMode = OpticalFlowMode.OFF,
    /** <1 = slow motion (stretches time), >1 = speed-up. Applied via setpts before interpolation. */
    val slowMotionFactor: Float = 1.0f,
    /** x264/x265 preset: ultrafast..veryslow. "medium" is the speed/quality balance point. */
    val encodePreset: String = "medium"
) {
    val outWidth: Int get() = resolution.dimensions(orientation).first
    val outHeight: Int get() = resolution.dimensions(orientation).second
    val pixelFormat: String = bitDepth.pixFmt8
    val fileExtension: String = codec.extension

    /** Rough output size in bytes for a clip of [durationSec] seconds (ABR mode only). */
    fun estimatedSizeBytes(durationSec: Long): Long? =
        if (bitrateMode == BitrateMode.ABR)
            (bitrateMbps * 1_000_000L + audioBitrateKbps * 1_000L) * durationSec / 8
        else null

    companion object {
        val DEFAULT_1080P60 = ExportSettings(
            resolution = ExportResolution.P1080, frameRate = ExportFrameRate.FPS_60,
            bitrateMbps = 20
        )
        val DEFAULT_4K60 = ExportSettings(
            resolution = ExportResolution.P4K, frameRate = ExportFrameRate.FPS_60,
            bitrateMbps = 60
        )

        /** One-tap export presets (name -> settings). */
        val PRESETS: Map<String, ExportSettings> = mapOf(
            "1080p60" to DEFAULT_1080P60,
            "4K60" to DEFAULT_4K60,
            "8K60" to ExportSettings(
                resolution = ExportResolution.P8K, frameRate = ExportFrameRate.FPS_60,
                codec = VideoCodec.HEVC, bitDepth = BitDepth.BIT_10, bitrateMbps = 200
            ),
            "YouTube 1440p60" to ExportSettings(
                resolution = ExportResolution.P1440, frameRate = ExportFrameRate.FPS_60,
                bitrateMbps = 40
            ),
            "TikTok/Reels 1080x1920 60" to ExportSettings(
                resolution = ExportResolution.P1080, orientation = ExportOrientation.PORTRAIT,
                frameRate = ExportFrameRate.FPS_60, bitrateMbps = 16
            ),
            "Square 1080 30" to ExportSettings(
                resolution = ExportResolution.P1080, orientation = ExportOrientation.SQUARE,
                bitrateMbps = 14
            ),
            "Slow-Mo 120 (optical flow)" to ExportSettings(
                resolution = ExportResolution.P1080, frameRate = ExportFrameRate.FPS_120,
                bitrateMbps = 45, opticalFlow = OpticalFlowMode.MINTERPOLATE,
                slowMotionFactor = 0.25f
            ),
            "Archive CRF18" to ExportSettings(
                resolution = ExportResolution.P4K, frameRate = ExportFrameRate.FPS_30,
                codec = VideoCodec.HEVC, bitrateMode = BitrateMode.CRF, crf = 18
            ),
            "Small 480p" to ExportSettings(
                resolution = ExportResolution.P480, frameRate = ExportFrameRate.FPS_30,
                bitrateMbps = 3
            )
        )
    }
}

/**
 * Builds the FFmpeg command for an export. This is a full re-encode (not stream copy),
 * which is required whenever resolution, fps, bitrate, codec or interpolation changes.
 *
 * Filter order: optional slow-motion time-stretch -> scale to target -> optical-flow
 * interpolation or fps conversion -> setsar. Audio gets a volume bump + AAC encode.
 */
fun buildExportCommand(
    inputPath: String,
    outputPath: String,
    startSec: Long,
    durationSec: Long,
    volume: Float,
    s: ExportSettings
): String {
    val filterParts = mutableListOf<String>()
    if (s.slowMotionFactor != 1.0f) {
        // setpts divides timestamps: factor 0.25 plays at 1/4 speed (4x longer).
        filterParts += "setpts=${1f / s.slowMotionFactor}*PTS"
    }
    filterParts += "scale=${s.outWidth}:${s.outHeight}:flags=lanczos"
    filterParts += when (s.opticalFlow) {
        OpticalFlowMode.MINTERPOLATE ->
            "minterpolate=fps=${s.frameRate.fps}:mi_mode=mci:mc_mode=aobmc:me_mode=bidir:vsbmc=1"
        OpticalFlowMode.BLEND -> "framerate=fps=${s.frameRate.fps}:interp_start=0:interp_end=255:scene=100"
        OpticalFlowMode.OFF -> "fps=fps=${s.frameRate.fps}"
    }
    filterParts += "setsar=1"

    val videoArgs = mutableListOf("-c:v", s.codec.ffmpegName, "-preset", s.encodePreset, "-pix_fmt", s.pixelFormat)
    when (s.bitrateMode) {
        BitrateMode.ABR -> {
            val br = s.bitrateMbps.coerceIn(1, 500) * 1_000_000
            videoArgs += listOf("-b:v", br.toString(), "-maxrate", br.toString(), "-bufsize", (br * 2).toString())
        }
        BitrateMode.CRF -> videoArgs += listOf("-crf", s.crf.coerceIn(0, 51).toString())
    }
    if (s.codec == VideoCodec.VP9) videoArgs += listOf("-row-mt", "1") // VP9-only speed flag

    val seek = if (startSec > 0) "-ss $startSec " else ""
    val dur = if (durationSec > 0) "-t $durationSec " else ""
    val vol = if (volume != 1.0f) " -af \"volume=$volume\"" else " -af \"volume=${volume.coerceIn(0f, 2f)}\""

    return "$seek-i \"$inputPath\" $dur-vf \"${filterParts.joinToString(",")}\" " +
        "${videoArgs.joinToString(" ")} -c:a aac -b:a ${s.audioBitrateKbps}k$vol " +
        "-movflags +faststart \"$outputPath\""
}
