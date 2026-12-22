package com.lighteditor.app.ui.compose.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lighteditor.app.R
import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import dagger.hilt.android. hilt.androidCompositionLocalOf
import dagger.hilt.android.lifecycle.lifecycleComponent

@lifecycleComponent
@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val project by viewModel.project.collectAsState()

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
                // Timeline area
                Text(
                    text = "Timeline Editor - Multi-track Video Editor",
                    style = MaterialTheme.typography.h6,
                    modifier = Modifier.fillMaxWidth()
                )

                // Tracks grid
                if (project.tracks.isEmpty()) {
                    AddTrackButton(viewModel = viewModel)
                } else {
                    TracksView(project = project, viewModel = viewModel)
                }

                Spacer(Modifier.height(8.dp))

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth().arrangement(Arrangement.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    // Add clip button
                    FilledButton(
                        onClick = { viewModel.showingAddTrackMenu = true },
                        enabled = false
                    ) {
                        Text("Add Clip")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // Export button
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
fun AddTrackButton(viewModel: VideoEditorViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(modifier = Modifier.pointerInput({}), onClick = {
                viewModel.addTrack(Track.TrackKind.VIDEO)
            }),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Batch,
            contentDescription = "Add track",
            tint = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Add Track",
            style = MaterialTheme.typography.body1,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TracksView(project: Project, viewModel: VideoEditorViewModel) {
    Column(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        project.tracks.forEachIndexed { index, track ->
            TrackHeader(
                trackIndex = index,
                track = track,
                onSelect = { viewModel.selectClip(it, 0) },
                onRemove = { viewModel.removeTrack(it) }
            )

            // Clip items within track
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.Start
            ) {
                track.clips.forEachIndexed { clipIndex, clip ->
                    ClipItem(
                        clip = clip,
                        clipIndex = clipIndex,
                        trackIndex = index,
                        onSelect = { viewModel.selectClip(it, clipIndex) },
                        onDelete = { /* TODO: implement */ }
                    )
                }

                // Add clip FAB for this track
                FloatingActionButton(
                    onClick = { /* Add clip to this track */ },
                    miniature = true,
                    icon = {
                        Icon(
                            imageVector = Icons.Add,
                            contentDescription = "Add clip to track"
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun TrackHeader(
    trackIndex: Int,
    track: Track,
    onSelect: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = 2.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            pressedColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track kind icon
            Icon(
                imageVector = when (track.kind) {
                    Track.TrackKind.VIDEO -> Icons.Video
                    Track.TrackKind.AUDIO -> Icons.Audio
                    Track.TrackKind.TEXT -> Icons.Text
                    Track.TrackKind.OVERLAY -> Icons.Outlined
                    else -> Icons.Folder
                },
                contentDescription = "Track kind",
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(8.dp))

            // Track name
            Text(
                text = when (track.kind) {
                    Track.TrackKind.VIDEO -> "Video Track ${trackIndex + 1}"
                    Track.TrackKind.AUDIO -> "Audio Track ${trackIndex + 1}"
                    Track.TrackKind.TEXT -> "Text Track ${trackIndex + 1}"
                    else -> "Track ${trackIndex + 1}"
                },
                style = MaterialTheme.typography.body Medium
            )

            Spacer(Modifier.weight(1f))

            // Remove track button
            Button(
                onClick = { onRemove(trackIndex) },
                style = TextButtonStyle
            ) {
                Text("Remove", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun ClipItem(
    clip: Clip,
    clipIndex: Int,
    trackIndex: Int,
    onSelect: (Int, Int) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .padding(4.dp),
        elevation = 1.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            pressedColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clip thumbnail placeholder
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(60.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                // TODO: Load clip thumbnail
                Text(
                    text = clip.videoPath != null ? "V" : "A",
                    style = MaterialTheme.typography.body2,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Clip info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Clip ${clipIndex + 1}",
                    style = MaterialTheme.typography.body2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${clip.speed}x speed",
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(8.dp))

            // Selection indicator
            if (clip.isSelected) {
                Icon(
                    imageVector = Icons.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Delete button
            Button(
                onClick = { onDelete() },
                style = TextButtonStyle
            ) {
                Icon(
                    imageVector = Icons.Delete,
                    contentDescription = "Delete clip"
                )
            }
        }
    }
}