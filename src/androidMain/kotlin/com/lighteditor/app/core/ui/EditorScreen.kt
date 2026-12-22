package com.lighteditor.app.ui.compose.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.lighteditor.app.R
import com.lighteditor.app.core.models.*
import com.lighteditor.app.core.ui.VideoEditorViewModel

@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState = viewModel.uiState
    val project = viewModel.project

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
        AppBarCard(
            title = "Light Editor",
            actions = {
                Button(onClick = { viewModel.importVideo() }) {
                    Text("Import")
                }
                Button(onClick = { /* export action */ }) {
                    Text("Export")
                }
            }
        )

        // Main content - Timeline area
        if (project.tracks.isEmpty()) {
            Text(
                text = "No video tracks added\nImport a video to get started",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            // Timeline display
            Text(
                text = "Timeline: ${project.tracks.size} tracks",
                modifier = Modifier.padding(8.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun AppBarCard(
    title: String,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(4.dp),
        elevation = 8.dp,
        shadowColor = MaterialTheme.colors.shadow
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

@Composable
fun TimelineArea(
    viewModel: VideoEditorViewModel,
    modifier: Modifier = Modifier
) {
    val project = viewModel.project
    val trimOperations = viewModel.trimOperations

    // Simple timeline representation
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.surface),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Each track
        project.tracks.forEachIndexed { trackIndex, track ->
            Row(
                modifier = Modifier
                    .height(80.dp)
                    .background(if (trackIndex == 0) Cyan else Gray),
                verticalAlignment = Alignment.CenterVertically
            ) {
                track.clips.forEachIndexed { clipIndex, clip ->
                    ClipElement(
                        clip = clip,
                        trackIndex = trackIndex,
                        clipIndex = clipIndex,
                        onSelect = { viewModel.selectClip(trackIndex, clipIndex) },
                        onTrimStart = { newStart ->
                            viewModel.trimClipStart(clip.id, newStart)
                        },
                        onTrimEnd = { newEnd ->
                            viewModel.trimClipEnd(clip.id, newEnd)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ClipElement(
    clip: Clip,
    trackIndex: Int,
    clipIndex: Int,
    onSelect: () -> Unit,
    onTrimStart: (Duration) -> Unit,
    onTrimEnd: (Duration) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelected = clip.isSelected
    val color = if (isSelected) Color.Yellow else MaterialTheme.colors.primary

    Box(
        modifier = modifier
            .width(80.dp)
            .height(50.dp)
            .background(color, CardShape geometric = CardShape.Rectangle)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = CenterArrangement.Center
        ) {
            Text(
                text = clip.videoPath?.takeIf { it.length > 20 }?.take(20) ?: "No video",
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.caption
            )
            Text(
                text = "${clip.startTime.inSeconds}s - ${clip.endTime.inSeconds}s",
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.caption
            )
        }
    }
}