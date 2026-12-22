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

@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val project by viewModel.project.collectAsState()
    val selectedClipId by viewModel.selectedClipId.collectAsState()
    val trimOps by viewModel.trimOperations.collectAsState()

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
                // Timeline area with clips and trim handles
                TimelineArea(
                    project = project,
                    selectedClipId = selectedClipId,
                    onClipSelect = { trackIndex, clipIndex ->
                        viewModel.selectClip(trackIndex, clipIndex)
                    },
                    onTrimStart = { clipId, newStart ->
                        viewModel.trimClipStart(clipId, newStart)
                    },
                    onTrimEnd = { clipId, newEnd ->
                        viewModel.trimClipEnd(clipId, newEnd)
                    }
                )

                // Export progress bar (shown during export)
                if (uiState.isExporting) {
                    ProgressBar(
                        modifier = Modifier.fillMaxWidth(),
                        indeterminate = false,
                        progress = uiState.exportProgress
                    )
                    Text(
                        text = "${(uiState.exportProgress * 100).toInt()}% exported",
                        modifier = Modifier.padding(8.dp)
                    )
                }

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
                        enabled = project.tracks.isNotEmpty() && !uiState.isExporting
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
    onClipSelect: (Int, Int) -> Unit,
    onTrimStart: (String, Duration) -> Unit,
    onTrimEnd: (String, Duration) -> Unit
) {
    // Calculate total timeline duration in seconds
    val totalDuration = remember {
        project.tracks.flatMap { it.clips.map { it.endTime - it.startTime } }.reduce(Duration.ZERO) { a, b -> a.plus(b) }
    }.inSeconds.coerceAtLeast(1)

    // Clip width calculation - scaled for UI (3px per second)
    clipWidthForDuration(durationSeconds: Int): Int {
        (durationSeconds * 3).coerceIn(50, 300)
    }

    // Clip drag state
    var clipDragState by remember { mutableStateOf(ClipDrag.NONE) }
    var draggedClipId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0) }

    ClipDrag enum class {
        NONE, START, END
    }

    // Calculate clip X position on timeline
    clipXFor(clip: Clip, totalDuration: Int, width: Float): Float {
        // Position based on clip start time
        val startRatio = clip.startTime.inSeconds.coerceAtLeast(0) / totalDuration
        return startRatio * width
    }

    clipDurationInSeconds(clip: Clip): Int {
        (clip.endTime - clip.startTime).inSeconds.coerceAtLeast(1)
    }

    // Find clip by ID
    findClipById(clipId: String): Clip? {
        project.tracks.flatMap { it.clips.filter { it.id == clipId } }.firstOrNull()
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

        // Draw clips with trim handles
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
                    width = width,
                    selectedClipId = selectedClipId,
                    onTrimStart = onTrimStart,
                    onTrimEnd = onTrimEnd
                )
            }
        }

        // Playhead indicator - show position of selected clip
        var playhead by remember { mutableStateOf(0) }
        
        if (selectedClipId != null) {
            val clip = findClipById(selectedClipId)
            if (clip != null) {
                playhead = clip.startTime.inSeconds
            }
        }

        // Draw playhead as vertical line
        Canvas(modifier = Modifier.size(3.dp, size.height)) {
            val playheadX = (playhead.toFloat() / totalDuration * width).coerceIn(0f, width - 1f)
            drawLine(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2f,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, size.height.toFloat())
            )
        }

        // Drag gestures container
        pointerInput(clipDragState, draggedClipId) {
            // Tap to select clip
            detectTapGestures(
                onPress = { _, _, _ ->
                    // Find clip under tap position - simplified: just reset drag
                    clipDragState = ClipDrag.NONE
                    draggedClipId = null
                    dragOffset = 0
                },
                onRelease = { _, _, _ ->
                    clipDragState = ClipDrag.NONE
                    draggedClipId = null
                    dragOffset = 0
                }
            )

            // Drag start detection - horizontal only triggers trim
            if (clipDragState == ClipDrag.NONE) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Only handle horizontal drags for trim
                        if (abs(delta.x) > abs(delta.y) * 2) {
                            // Horizontal drag detected
                            clipDragState = ClipDrag.START
                            draggedClipId = /* clip under drag */ null
                            dragOffset = delta.x.toInt()
                        }
                    },
                    onDragEnd = { ->
                        clipDragState = ClipDrag.NONE
                        draggedClipId = null
                        dragOffset = 0
                    }
                )
            }

            // Handle both start and end trim in one gesture based on position
            if (clipDragState == ClipDrag.START) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Convert pixel drag to seconds (10px ≈ 1 second)
                        val secondsDelta = delta.x.toInt() / 10
                        // Determine if trimming start or end based on clip position
                        // Left 25% of clip area = start handle, right 25% = end handle
                        val clipUnderDrag = findClipById(draggedClipId!!)
                        if (clipUnderDrag != null) {
                            val clipStartPx = clipXFor(clipUnderDrag, totalDuration, width)
                            val clipEndPx = clipStartPx + clipWidthForDuration(
                                clipDurationInSeconds(clipUnderDrag)
                            )
                            val clickX = dragOffset.coerceIn(0, width)
                            
                            // Check if clicking left third of clip = trim start
                            if (clickX < clipStartPx + clipWidthForDuration(
                                clipDurationInSeconds(clipUnderDrag)
                            ) * 0.25) {
                                // Trim start
                                onTrimStart(draggedClipId!!, java.time.Duration.ofSeconds(-secondsDelta))
                            } else {
                                // Trim end
                                onTrimEnd(draggedClipId!!, java.time.Duration.ofSeconds(secondsDelta))
                            }
                        }
                        dragOffset = delta.x.toInt()
                    },
                    onDragEnd = { ->
                        clipDragState = ClipDrag.NONE
                        draggedClipId = null
                        dragOffset = 0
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
                    width = width,
                    selectedClipId = selectedClipId,
                    clipDuration = clipDurationInSeconds(clip),
                    onTrimStart = onTrimStart,
                    onTrimEnd = onTrimEnd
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
    dragState: VideoEditorViewModel.ClipDrag,
    draggedClipId: MutableState<String?>,
    dragOffset: Int,
    totalDuration: Int,
    width: Float,
    selectedClipId: String?,
    clipDuration: Int,
    onTrimStart: (String, Duration) -> Unit,
    onTrimEnd: (String, Duration) -> Unit
) {
    // Calculate clip position on timeline
    val clipX = clipXFor(clip, totalDuration, width)

    // Handle drag highlights - check if over start or end handle
    // Left 20% of clip = start handle, right 20% = end handle
    val clipWidth = clipWidthForDuration(clipDuration)
    val isStartHandle = dragState == VideoEditorViewModel.ClipDrag.START && 
        (draggedClipId?.value ?? "") == clip.id && 
        dragOffset.coerceIn(0, clipWidth) < clipWidth * 0.2
    val isEndHandle = dragState == VideoEditorViewModel.ClipDrag.END && 
        (draggedClipId?.value ?? "") == clip.id && 
        (dragOffset - clipX).coerceIn(0, clipWidth) > clipWidth * 0.8

    Card(
        modifier = Modifier
            .width(clipWidth.coerceAtMost(300.dp))
            .height(40.dp)
            .x(clipX)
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
                text = "${clipDuration}s",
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

            // Start trim handle area (left side)
            if (isStartHandle) {
                Icon(
                    imageVector = Icons.Remove,
                    contentDescription = "Trim start",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // End trim handle area (right side)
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