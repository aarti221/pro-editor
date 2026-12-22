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
                // Timeline area with playhead
                TimelineArea(
                    project = project,
                    selectedClipId = selectedClipId,
                    onClipSelect = { trackIndex, clipIndex in
                        viewModel.selectClip(trackIndex, clipIndex)
                    },
                    onTrimStartChange = { /* TODO: implement trim handling */ },
                    onTrimEndChange = { /* TODO: implement trim handling */ }
                )

                Spacer(Modifier.height(8.dp))

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth().arrangement(Arrangement.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    FilledButton(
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
    onClipSelect: (Int, Int) -> Unit,
    onTrimStartChange: (Duration) -> Unit,
    onTrimEndChange: (Duration) -> Unit
) {
    var playheadPosition by remember { mutableStateOf(0.0) }
    var isDraggingPlayhead by remember { mutableStateOf(false) }

    // Calculate total timeline duration
    val totalDuration by remember {
        val proj = project
        proj.tracks.flatMap { it.clips.map { it.endTime - it.startTime } }.reduce(Duration.ZERO) { a, b -> a.plus(b) }
    }

    // Timeline track
    Box(
        modifier = Modifier
            .fillMaxSize()
            .height(120.dp)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Start
    ) {
        // Draw tracks
        project.tracks.forEachIndexed { trackIndex, track ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                // Track label
                Text(
                    text = when (track.kind) {
                        Track.TrackKind.VIDEO -> "Video Track ${trackIndex + 1}"
                        Track.TrackKind.AUDIO -> "Audio Track ${trackIndex + 1}"
                        else -> "Track ${trackIndex + 1}"
                    },
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(150.dp)
                )

                // Clips within track
                track.clips.forEachIndexed { clipIndex, clip ->
                    ClipOnTimeline(
                        clip = clip,
                        clipIndex = clipIndex,
                        trackIndex = trackIndex,
                        onSelect = { onClipSelect(trackIndex, clipIndex) },
                        onTrimStartChange = onTrimStartChange,
                        onTrimEndChange = onTrimEndChange
                    )
                }
            }
        }

        // Playhead (current time indicator)
        if (isDraggingPlayhead) {
            // During drag, show vertical line
            Canvas(modifier = Modifier.size(4.dp, totalDuration.toFloat())) {
                drawLine(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2f,
                    startOffset = playheadPosition.toFloat(),
                    endOffset = playheadPosition.toFloat()
                )
            }
        } else {
            // Default playhead position
            Canvas(modifier = Modifier.size(4.dp, totalDuration.toFloat())) {
                drawLine(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2f,
                    startOffset = calculatePlayheadPosition(totalDuration, selectedClipId),
                    endOffset = calculatePlayheadPosition(totalDuration, selectedClipId)
                )
            }
        }

        // Drag interaction for playhead
        Modifier.pointerInput(playheadPosition) {
            if (!isDraggingPlayhead) {
                detectTapGestures(
                    onPress = { _, _, _ ->
                        isDraggingPlayhead = true
                    },
                    onRelease = { _, _, _ ->
                        isDraggingPlayhead = false
                    }
                )
            }

            if (isDraggingPlayhead) {
                detectDragGestures(
                    onDrag = { delta ->
                        // Convert drag distance to timeline position
                        val newPosition = playheadPosition + delta.x
                        // Clamp to timeline bounds
                        val clamped = newPosition.clamp(0f.toFloat(), totalDuration.toFloat())
                        playheadPosition = clamped
                    },
                    onDragEnd = { ->
                        isDraggingPlayhead = false
                        // TODO: update view model with new playhead position
                    }
                )
            }
        }
    }

    // Helper function for playhead position
    private fun calculatePlayheadPosition(totalDuration: Duration, selectedClipId: String?): Float {
        if (selectedClipId == null) return 0f
        // Find the selected clip and calculate its position
        // Simplified: return position based on total duration
        return 0f
    }
}

@Composable
fun ClipOnTimeline(
    clip: Clip,
    clipIndex: Int,
    trackIndex: Int,
    onSelect: (Int, Int) -> Unit,
    onTrimStartChange: (Duration) -> Unit,
    onTrimEndChange: (Duration) -> Unit
) {
    // Calculate clip position and width on timeline
    val clipDuration = clip.endTime - clip.startTime
    val clipWidth = (clipDuration.inSeconds * 100).toInt() // scaled for UI

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .width(clipWidth.coerceAtMost(200.dp))
            .padding(2.dp),
        elevation = 1.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            pressedColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clip thumbnail placeholder
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                // TODO: Load clip thumbnail
                Text(
                    text = clip.videoPath != null ? "V" : "A",
                    style = MaterialTheme.typography.body2,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.width(4.dp))

            // Clip info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Clip ${clipIndex + 1}",
                    style = MaterialTheme.typography.body2,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
                Text(
                    text = "${clipDuration.inSeconds}s",
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(4.dp))

            // Selection indicator
            if (clip.isSelected) {
                Icon(
                    imageVector = Icons.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Trim handles (drag edges)
            // Start trim handle
            PointerInterceptor(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface),
                pointerInput = {},
                onPointerEvent = { event ->
                    // TODO: implement trim start drag
                    Unit
                }
            )

            // End trim handle
            PointerInterceptor(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .align(Alignment.End),
                pointerInput = {},
                onPointerEvent = { event ->
                    // TODO: implement trim end drag
                    Unit
                }
            )
        }
    }
}