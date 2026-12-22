package com.lighteditor.app.core.models

import java.util.*

data class Track(
    val id: String = java.util.UUID.randomUUID().toString(),
    val kind: TrackKind = TrackKind.VIDEO,
    val clips: MutableList<Clip> = mutableListOf(),
    var isLocked: Boolean = false
)

enum class TrackKind {
    VIDEO, AUDIO, TEXT, OVERLAY
}