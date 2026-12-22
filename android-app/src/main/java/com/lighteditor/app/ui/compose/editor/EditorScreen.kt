package com.lighteditor.app.ui.compose.editor

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.ExportFrameRate
import com.lighteditor.app.core.models.ExportResolution
import com.lighteditor.app.core.models.ExportSettings
import com.lighteditor.app.core.models.OpticalFlowMode
import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.TrackKind
import com.lighteditor.app.core.models.VideoCodec
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import com.lighteditor.app.ui.compose.text.TextOverlayScreen
import com.lighteditor.app.ui.compose.transitions.TransitionsScreen
import java.time.Duration
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    navController: NavHostController = rememberNavController()
) {
    val uiState by viewModel.uiState.collectAsState(initial = VideoEditorViewModel.UiState.INITIAL)
    val project by viewModel.project.collectAsState(initial = Project())
    val selectedClipId by viewModel.selectedClipId.collectAsState(initial = null)
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("light editor") },
                actions = {
                    IconButton(onClick = { viewModel.importVideo() }) {
                        Icon(Icons.Default.Add, contentDescription = "Import video")
                    }
                    IconButton(onClick = { viewModel.showExportDialog(true) }) {
                        Icon(Icons.Default.Share, contentDescription = "Export video")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                val route = navController.currentBackStackEntry?.destination?.route
                NavigationBarItem(
                    selected = route == "timeline",
                    onClick = { navController.navigate("timeline") { popUpTo("timeline") } },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Timeline") },
                    label = { Text("Timeline") }
                )
                NavigationBarItem(
                    selected = route == "transitions",
                    onClick = { navController.navigate("transitions") },
                    icon = { Icon(Icons.Default.ArrowForward, contentDescription = "Transitions") },
                    label = { Text("Transitions") }
                )
                NavigationBarItem(
                    selected = route == "text",
                    onClick = {
                        if (selectedClipId != null) navController.navigate("text")
                        else Toast.makeText(context, "Select a clip first", Toast.LENGTH_SHORT).show()
                    },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Text") },
                    label = { Text("Text") }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "timeline",
            modifier = Modifier.padding(padding)
        ) {
            composable("timeline") {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = { viewModel.addTrack(TrackKind.VIDEO) }) { Text("+ Video track") }
                        Button(onClick = { viewModel.addTrack(TrackKind.AUDIO) }) { Text("+ Audio track") }
                    }
                    TimelineArea(
                        project = project,
                        selectedClipId = selectedClipId,
                        onClipSelect = { trackIndex, clipIndex -> viewModel.selectClip(trackIndex, clipIndex) },
                        onTrimStart = { clipId, newStart -> viewModel.trimClipStart(clipId, newStart) },
                        onTrimEnd = { clipId, newEnd -> viewModel.trimClipEnd(clipId, newEnd) },
                        onRemoveTrack = { index -> viewModel.removeTrack(index) }
                    )
                }
            }

            composable("transitions") {
                TransitionsScreen(
                    viewModel = viewModel,
                    navController = navController,
                    onApplyTransition = { type, duration ->
                        viewModel.setSelectedTransitionType(type)
                        viewModel.applyTransition(duration.toMillis())
                        navController.popBackStack()
                    }
                )
            }

            composable("text") {
                val selectedClip = selectedClipId?.let { id ->
                    project.tracks.flatMap { it.clips }.firstOrNull { it.id == id }
                }
                if (selectedClip != null) {
                    TextOverlayScreen(viewModel = viewModel, navController = navController, clip = selectedClip)
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Select a clip on the timeline first")
                    }
                }
            }
        }

        if (uiState.showingExportDialog) {
            ExportSettingsDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.showExportDialog(false) }
            )
        }
    }
}

@Composable
fun TimelineArea(
    project: Project,
    selectedClipId: String?,
    onClipSelect: (Int, Int) -> Unit,
    onTrimStart: (String, Duration) -> Unit,
    onTrimEnd: (String, Duration) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (project.tracks.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No tracks yet.\nImport a video or add a track to begin.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(project.tracks) { trackIndex, track ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${track.kind.name.lowercase().replaceFirstChar { it.uppercase() }} · ${track.clips.size} clips",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onRemoveTrack(trackIndex) }) { Text("Remove") }
                    }
                    LazyRow(
                        Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(track.clips) { clipIndex, clip ->
                            ClipElement(
                                clip = clip,
                                isSelected = clip.id == selectedClipId,
                                onClick = { onClipSelect(trackIndex, clipIndex) },
                                onTrimStart = { onTrimStart(clip.id, it) },
                                onTrimEnd = { onTrimEnd(clip.id, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClipElement(
    clip: Clip,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTrimStart: (Duration) -> Unit,
    onTrimEnd: (Duration) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .width(160.dp)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                MaterialTheme.shapes.small
            )
            .border(
                2.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                MaterialTheme.shapes.small
            )
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Text(
            clip.videoPath?.substringAfterLast('/') ?: "clip",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            "${clip.startTime.seconds}s – ${clip.endTime.seconds}s",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onTrimStart(clip.startTime + Duration.ofSeconds(1)) }) { Text("S+") }
            TextButton(onClick = { onTrimStart(clip.startTime - Duration.ofSeconds(1)) }) { Text("S-") }
            TextButton(onClick = { onTrimEnd(clip.endTime + Duration.ofSeconds(1)) }) { Text("E+") }
            TextButton(onClick = { onTrimEnd(clip.endTime - Duration.ofSeconds(1)) }) { Text("E-") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSettingsDialog(
    viewModel: VideoEditorViewModel,
    onDismiss: () -> Unit
) {
    val settings by viewModel.exportSettings.collectAsState(initial = ExportSettings.DEFAULT_1080P60)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export settings") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("Quick presets", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("1080p60", "4K60", "8K60", "Slow-Mo 120 (optical flow)", "Small 480p")) { name ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.applyExportPreset(name) },
                                label = { Text(name) }
                            )
                        }
                    }
                }
                item {
                    Text("Resolution", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExportResolution.entries.toList()) { res ->
                            FilterChip(
                                selected = settings.resolution == res,
                                onClick = { viewModel.setExportResolution(res) },
                                label = { Text(res.label) }
                            )
                        }
                    }
                }
                item {
                    Text("Frame rate", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExportFrameRate.entries.toList()) { fps ->
                            FilterChip(
                                selected = settings.frameRate == fps,
                                onClick = { viewModel.setExportFrameRate(fps) },
                                label = { Text("${fps.fps} fps") }
                            )
                        }
                    }
                }
                item {
                    Text("Codec", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VideoCodec.entries.toList()) { codec ->
                            FilterChip(
                                selected = settings.codec == codec,
                                onClick = { viewModel.setExportCodec(codec) },
                                label = { Text(codec.name) }
                            )
                        }
                    }
                }
                item {
                    Text("Bitrate: ${settings.bitrateMbps} Mbps", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.bitrateMbps.toFloat(),
                        onValueChange = {
                            viewModel.setExportBitrate(
                                com.lighteditor.app.core.models.BitrateMode.ABR,
                                it.roundToInt(),
                                settings.crf
                            )
                        },
                        valueRange = 1f..200f
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Optical flow interpolation", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Smooth slow-motion / fps conversion (slower export)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = settings.opticalFlow != OpticalFlowMode.OFF,
                            onCheckedChange = {
                                viewModel.setOpticalFlow(
                                    if (it) OpticalFlowMode.MINTERPOLATE else OpticalFlowMode.OFF,
                                    settings.slowMotionFactor
                                )
                            }
                        )
                    }
                }
                item {
                    Text(
                        "Output: ${settings.outWidth}×${settings.outHeight} @ ${settings.frameRate.fps}fps · " +
                            "${settings.bitrateMbps} Mbps · ${settings.codec.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                viewModel.exportProject()
            }) { Text("Export") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
