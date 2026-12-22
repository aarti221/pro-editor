package com.lighteditor.app.ui.compose.editor

import androidx.compose.foundation.*;
import androidx.compose.foundation.layout.*;
import androidx.compose.foundation.pointer.*;
import androidx.compose.material3.*;
import androidx.compose.runtime.*;
import androidx.compose.ui.*;
import androidx.compose.ui.graphics.*;
import androidx.compose.ui.unit.dp
import com.lighteditor.app.R
import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.Track
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import kotlin.math.floor

@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val project by viewModel.project.collectAsState()
    val selectedClipId by viewModel.selectedClipId.collectAsState()

    MaterialTheme {
        Scaffold(
            scaffoldState = rememberScaffoldState(),
            bottomBar = {
                BottomAppBar(
                    style = BottomAppBarStyle.NAVIGATION_BAR,
                    content = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.weight(1f))
                            Button(onClick = { viewModel.addTrack(Track.TrackKind.VIDEO) }) {
                                Icon(
                                    imageVector = Icons.Add,
                                    contentDescription = "Add video track"
                                )
                            }
                            Button(onClick = { viewModel.showingExportDialog = true }) {
                                Icon(
                                    imageVector = Icons.Export,
                                    contentDescription = "Export video"
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.start
            ) {
                // Timeline area - shows clips as resizable bars
                TimelineArea(
                    project = project,
                    selectedClipId = selectedClipId,
                    onClipSelect = { trackIndex, clipIndex ->
                        viewModel.selectClip(trackIndex, clipIndex)
                    }
                )

                Spacer(Modifier.height(8.dp))

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth().arrangement(Arrangement.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { viewModel.addTrack(Track.TrackKind.VIDEO) },
                        enabled = project.tracks.isNotEmpty()
                    ) {
                        Text("Add Track")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.exportProject() },
                        enabled = project.tracks.isNotEmpty()
                    ) {
                        Text("Export")
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun TimelineArea(
    project: Project,
    selectedClipId: String?,
    onClipSelect: (Int, Int) -> Unit
) {
    // Calculate total timeline duration
    val totalDuration = remember {
        project.tracks.flatMap { it.clips.map { it.endTime - it.startTime } }.reduce(Duration.ZERO) { a, b -> a.plus(b) }
    }.inSeconds.coerceAtLeast(1)

    // Clip width calculation - scaled for UI
    clipWidthForDuration(durationSeconds: Int): Int {
        (durationSeconds * 3).coerceIn(50, 300)
    }

    // Find clip by ID
    findClipById(clipId: String): Clip? {
        project.tracks.flatMap { it.clips.filter { it.id == clipId } }.firstOrNull()
    }

    // Clip drag state
    var clipDragState by remember { mutableStateOf(ClipDrag.NONE) }
    var draggedClipId by remember { mutableStateOf<String?>(null))
    var dragOffset by remember { mutableStateOf(0) }

    ClipDrag enum class {
        NONE, START, END
    }

    // Draw timeline
    Box(
        modifier = Modifier
            .fillMaxSize()
            .height(80.dp)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Start
    ) {
        // Timeline background ruler
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            // Draw every-second markers
            for (i in 0 until totalDuration) {
                val x = (i.toFloat() / totalDuration * width).coerceIn(0f, width - 1f)
                if (i % 10 == 0) {
                    drawLine(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        strokeWidth = 1f,
                        start = Offset(x, 0f),
                        end = Offset(x, 8f)
                    )
                } else {
                    drawLine(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        strokeWidth = 1f,
                        start = Offset(x, 0f),
                        end = Offset(x, 4f)
                    )
                }
            }
        }

        // Draw clips
        project.tracks.forEachIndexed { trackIndex, track ->
            track.clips.forEachIndexed { clipIndex, clip ->
                ClipElement(
                    clip = clip,
                    clipIndex = clipIndex,
                    trackIndex = trackIndex,
                    onSelect = { onClipSelect(trackIndex, clipIndex) },
                    dragState = clipDragState,
                    draggedClipId = draggedClipId,
                    dragOffset = dragOffset,
                    totalDuration = totalDuration,
                    width = width
                )
            }
        }

        // Playhead indicator
        var playhead by remember { mutableStateOf(0) }
        
        // Set playhead based on selected clip
        if (selectedClipId != null) {
            val clip = findClipById(selectedClipId)
            if (clip != null) {
                playhead = clip.startTime.inSeconds
            }
        }

        // Draw playhead
        Canvas(modifier = Modifier.size(3.dp, size.height)) {
            drawLine(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2f,
                start = Offset(playhead.toFloat() / totalDuration * width, 0f),
                end = Offset(playhead.toFloat() / totalDuration * width, size.height.toFloat())
            )
        }

        // Drag gestures for clips and playhead
        pointerInput(clipDragState, draggedClipId) {
            // Double-tap to select clip
            detectTapGestures(
                onPress = { _, _, _ ->
                    // Find clip under tap
                    // TODO: implement hit testing
                    clippedClipId = null
                    clipDragState = ClipDrag.NONE
                },
                onRelease = { _, _, _ ->
                    // Reset drag state on release
                    clipDragState = ClipDrag.NONE
                    draggedClipId = null
                }
            )

            // Drag start detection
            if (clipDragState == ClipDrag.NONE) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Determine if dragging start or end handle
                        // TODO: implement handle detection
                        clipDragState = ClipDrag.START
                        draggedClipId = /* clip under drag */ null
                        dragOffset = 0
                    },
                    onDragEnd = { ->
                        clipDragState = ClipDrag.NONE
                        draggedClipId = null
                    }
                )
            }

            // Dragging start handle
            if (clipDragState == ClipDrag.START) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Trim clip start
                        val clip = findClipById(draggedClipId!!)
                        if (clip != null) {
                            val newStart = clip.startTime - java.time.Duration.ofSeconds(delta.x.toInt() / 10)
                            onTrimStartChange(clip.id, newStart)
                        }
                        dragOffset = delta.x
                    },
                    onDragEnd = { ->
                        clipDragState = ClipDrag.NONE
                        draggedClipId = null
                    }
                )
            }

            // Dragging end handle
            if (clipDragState == ClipDrag.END) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Trim clip end
                        val clip = findClipById(draggedClipId!!)
                        if (clip != null) {
                            val newEnd = clip.endTime + java.time.Duration.ofSeconds(delta.x.toInt() / 10)
                            onTrimEndChange(clip.id, newEnd)
                        }
                        dragOffset = delta.x
                    },
                    onDragEnd = { ->
                        clipDragState = ClipDrag.NONE
                        draggedClipId = null
                    }
                )
            }
        }

        // Clip elements drawn on top
        project.tracks.forEachIndexed { trackIndex, track ->
            track.clips.forEachIndexed { clipIndex, clip ->
                ClipElement(
                    clip = clip,
                    clipIndex = clipIndex,
                    trackIndex = trackIndex,
                    onSelect = { onClipSelect(trackIndex, clipIndex) },
                    dragState = clipDragState,
                    draggedClipId = draggedClipId,
                    dragOffset = dragOffset,
                    totalDuration = totalDuration,
                    width = width
                )
            }
        }
    }
}

@Composable
fun ClipElement(
    clip: Clip,
    clipIndex: Int,
    trackIndex: Int,
    onSelect: (Int, Int) -> Unit,
    dragState: ClipDrag,
    draggedClipId: MutableState<String?>,
    dragOffset: Int,
    totalDuration: Int,
    width: Float
) {
    // Calculate clip position and size
    val clipDurationSeconds = (clip.endTime - clip.startTime).inSeconds.coerceAtLeast(1)
    val clipX = // TODO: calculate based on clip position in timeline
    val clipWidth = clipWidthForDuration(clipDurationSeconds)

    // Handle drag highlights
    val isStartHandle = dragState == ClipDrag.START && draggedClipId?.value == clip.id
    val isEndHandle = dragState == ClipDrag.END && draggedClipId?.value == clip.id

    Card(
        modifier = Modifier
            .width(clipWidth.coerceAtMost(300.dp))
            .height(40.dp)
            .x(clipX) // TODO: apply x offset
            .padding(1.dp),
        elevation = if (isStartHandle || isEndHandle) 4.dp else 1.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            pressedColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clip thumbnail placeholder
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(30.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = clip.videoPath != null ? "V" : "A",
                    style = MaterialTheme.typography.body2,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.width(4.dp))

            // Clip duration
            Text(
                text = "${clipDurationSeconds}s",
                style = MaterialTheme.typography.body1,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )

            Spacer(Modifier.weight(1f))

            // Selection indicator
            if (clip.id == selectedClipId) {
                Icon(
                    imageVector = Icons.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Start trim handle (left edge)
            if (isStartHandle) {
                Icon(
                    imageVector = Icons.Remove,
                    contentDescription = "Trim start",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // End trim handle (right edge)
            if (isEndHandle) {
                Icon(
                    imageVector = Icons.Add,
                    contentDescription = "Trim end",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}