package com.lighteditor.app.ui.compose.transitions

import androidx.compose.foundation.*;
import androidx.compose.foundation.layout.*;
import androidx.compose.foundation.pointer.*;
import androidx.compose.material3.*;
import androidx.compose.runtime.*;
import androidx.compose.ui.*;
import androidx.compose.ui.graphics.*;
import androidx.compose.ui.unit.dp
import com.lighteditor.app.R
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import kotlin.math.floor

@Composable
fun TransitionsScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    onApplyTransition: (Clip, TransitionType, Duration) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val project by viewModel.project.collectAsState()

    MaterialTheme {
        Scaffold(
            scaffoldState = rememberScaffoldState(),
            topBar = {
                TopAppBar(
                    title = { Text("Transitions") },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Back,
                            contentDescription = "Back",
                            onClick = { /* return to editor */ }
                        )
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Transitions category selector
                TabRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = Padding(horizontal = 4.dp),
                    tabs = {
                        val transitionTypes = arrayListOf(
                            TransitionType.FADE,
                            TransitionType.SLIDE,
                            TransitionType.WIPE,
                            TransitionType.SPIN,
                            TransitionType.MASK,
                            TransitionType.DISSOLVE
                        )

                        transitionTypes.forEach { transitionType ->
                            Tab(
                                selected = uiState.selectedTransitionType == transitionType,
                                onClick = {
                                    viewModel.selectedTransitionType = transitionType
                                }
                            ) {
                                Text(transitionType.displayName)
                            }
                        }
                    },
                    indicator = {
                        Box(
                            modifier = Modifier.height(2.dp),
                            background = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                Spacer(Modifier.height(8.dp))

                // Available transitions list
                if (project.tracks.isEmpty() || project.tracks[0].clips.size < 2) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                        background = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        content = {
                            Text(
                                text = "Add at least 2 clips to apply transitions",
                                style = MaterialTheme.typography.body1,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    )
                } else {
                    // Transition cards grid
    val availableTransitions = getAvailableTransitions(project)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        availableTransitions.forEach { transition ->
                            TransitionCard(
                                transition = transition,
                                isSelected = uiState.selectedTransitionType == transition.type,
                                onSelect = {
                                    viewModel.selectedTransitionType = transition.type
                                },
                                onApply = {
                                    // Apply transition between clips
                                    val clipIndex = it.clipIndex
                                    val targetClipIndex = if (clipIndex < project.tracks[0].clips.size - 1) {
                                        clipIndex + 1
                                    } else {
                                        clipIndex
                                    }
                                    val targetClip = project.tracks[0].clips[targetClipIndex]
                                    onApplyTransition(
                                        targetClip,
                                        transition.type,
                                        transition.duration
                                    )
                                    // Return to editor screen
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransitionCard(
    transition: TransitionInfo,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onApply: () -> Unit
) {
    val colors = if (isSelected) {
        MaterialTheme.colorScheme.copy(
            primary = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        )
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        elevation = 1.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            pressedColor = colors
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            // Transition type icon and name
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = transition.icon,
                    contentDescription = transition.displayName,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = transition.displayName,
                    style = MaterialTheme.typography.body1,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
            }

            // Transition duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${transition.duration.inSeconds}s",
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                // Duration selector pills
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(duration = Duration.ofSeconds(0.5f), selected = transition.duration.inSeconds == 0) {
                        onSelect()
                    }
                    PillButton(duration = Duration.ofSeconds(1f), selected = transition.duration.inSeconds == 1) {
                        onSelect()
                    }
                    PillButton(duration = Duration.ofSeconds(2f), selected = transition.duration.inSeconds == 2) {
                        onSelect()
                    }
                }
            }
        }
    }
}

@Composable
fun PillButton(
    duration: Duration,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = if (selected) {
        MaterialTheme.colorScheme.copy(
            primary = MaterialTheme.colorScheme.primary
        )
    } else {
        MaterialTheme.colorScheme.surface
    }

    Box(
        modifier = Modifier
            .width(40.dp)
            .height(24.dp)
            .background(colors.primary)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
        content = {
            Text(
                text = "${duration.inSeconds}s",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    )
}

@Composable
fun getAvailableTransitions(project: Project): List<TransitionInfo> {
    // Return transitions that can be applied based on project state
    listOf(
        TransitionInfo(
            type = TransitionType.FADE,
            displayName = "Fade",
            icon = Icons.Fade,
            duration = Duration.ofSeconds(0.5f)
        ),
        TransitionInfo(
            type = TransitionType.SLIDE,
            displayName = "Slide",
            icon = Icons.ArrowForward,
            duration = Duration.ofSeconds(0.5f)
        ),
        TransitionInfo(
            type = TransitionType.WIPE,
            displayName = "Wipe",
            icon = Icons.Remove,
            duration = Duration.ofSeconds(0.5f)
        ),
        TransitionInfo(
            type = TransitionType.SPIN,
            displayName = "Spin",
            icon = Icons.ArrowDropDown,
            duration = Duration.ofSeconds(0.75f)
        ),
        TransitionInfo(
            type = TransitionType.MASK,
            displayName = "Mask",
            icon = Icons.Image,
            duration = Duration.ofSeconds(0.5f)
        ),
        TransitionInfo(
            type = TransitionType.DISSOLVE,
            displayName = "Dissolve",
            icon = Icons.Transform,
            duration = Duration.ofSeconds(0.5f)
        )
    )
}

data class TransitionInfo(
    val type: TransitionType,
    val displayName: String,
    val icon: Int,
    val duration: Duration
)

enum class TransitionType {
    FADE("Fade"),
    SLIDE("Slide"),
    WIPE("Wipe"),
    SPIN("Spin"),
    MASK("Mask"),
    DISSOLVE("Dissolve");

    val displayName: String
        get() = name.capitalize()
}