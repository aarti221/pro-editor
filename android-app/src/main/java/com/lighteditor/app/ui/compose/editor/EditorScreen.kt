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
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHostController

@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    navController: NavController = rememberNavController()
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
                            Button(onClick = {
                                // Navigate to transitions screen
                                if (project.tracks.isNotEmpty() && project.tracks[0].clips.size >= 2) {
                                    navController.navigate("transitions")
                                } else {
                                    // Show toast to add clips
                                    Toast.makeText(
                                        applicationContext!!,
                                        "Add at least 2 clips first",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Transform,
                                    contentDescription = "Transitions"
                                )
                            }
                            Button(onClick = {
                                // Navigate to text overlay screen if a clip is selected
                                if (selectedClipId != null) {
                                    navController.navigate("text-overlay")
                                } else {
                                    Toast.makeText(
                                        applicationContext!!,
                                        "Select a clip first",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Text,
                                    contentDescription = "Text"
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
            // Use navigation component for screen switching
            NavHost(
                navController = navController,
                startDestination = "timeline",
                incrementalBack = true
            ) {
                // Timeline screen - main editor
                composable("timeline") {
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
                }

                // Transitions screen
                composable("transitions") {
                    TransitionsScreen(
                        onApplyTransition = { clip, transitionType, duration ->
                            // Apply transition effect between clips
                            // TODO: Implement transition application
                            Toast.makeText(
                                applicationContext!!,
                                "Transition applied: ${transitionType.displayName}",
                                Toast.LENGTH_SHORT
                            ).show()
                            // Return to editor
                            navController.popBackStack()
                        }
                    )
                }

                // Text overlay screen
                composable("text-overlay") {
                    // Find the selected clip
                    val selectedClip = selectedClipId?.let { id ->
                        project.tracks.flatMap { it.clips.filter { it.id == id } }.firstOrNull()
                    } ?: clip

                    TextOverlayScreen(
                        viewModel = viewModel,
                        navController = navController,
                        clip = selectedClip
                    )
                }
            }
        }
    }