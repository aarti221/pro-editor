package com.lighteditor.app.core.models

import java.util.*

data class ColorSpacePreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Color Space",
    val colorSpace: ColorSpace = ColorSpace.REC_709,
    val bitDepth: BitDepth = BitDepth.BIT_8,
    val description: String = "",
    val isSupportingLog: Boolean = false,
    val logType: String? = null,  // S-Log3, C-Log, V-Log, etc.
    val opticalFlow: Boolean = false,  // Support for frame interpolation
    val exportPreset: ExportPreset = ExportPreset.DEFAULT,
    val thumbnailPath: String? = null,
    val isCustom: Boolean = false
)

enum class ColorSpace {
    REC_709,     // Standard HDTV
    REC_2020,    // UHD HDR
    DCI_P3,      // Digital Cinema
    ACES,        // Academy Color Encoding System
    PROTUNE,     // Professional monitor
    HLG,         // Hybrid Log-Gamma (HDR)
    S_LOG3,      // Sony S-Log3
    C_LOG,       // Canon C-Log
    V_LOG,       // Panasonic V-Log
    ARRI_LOG_C,  // ARRI Log C
    RED_LOG,     // RED Log
    BLACKMAGIC,  // Blackmagic RAW
}

enum class BitDepth {
    BIT_8,   // 8-bit (standard)
    BIT_10,  // 10-bit (professional)
    BIT_12,  // 12-bit (cinema)
    BIT_16   // 16-bit (high dynamic range)
}

data class ExportPreset(
    val name: String = "Default",
    val resolution: Int = 3840,  // Width in pixels (3840=4K, 7680=8K)
    val frameRate: Int = 30,     // Frames per second
    val bitrate: Long = 50000000, // Bitrate in bits per second (50Mbps default)
    val codec: String = "h264",  // Video codec
    val pixelFormat: String = "yuv420p", // Pixel format
    val useOpticalFlow: Boolean = false, // Frame interpolation for slow-mo
    val slowMotionFactor: Float = 1.0f   // Slow motion multiplier (0.5=half speed, 2.0=2x)
) {
    companion object {
        val DEFAULT = ExportPreset()
    }
}