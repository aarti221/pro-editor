package com.lighteditor.app.ui.compose.transitions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lighteditor.app.core.models.Project
import com.lighteditor.app.core.models.TransitionType
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitionsScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    navController: NavController,
    onApplyTransition: (TransitionType, Duration) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState(initial = VideoEditorViewModel.UiState.INITIAL)
    val project by viewModel.project.collectAsState(initial = Project())
    var durationMs by remember { mutableStateOf(500L) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transitions") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabRow(selectedTabIndex = TransitionType.entries.indexOf(uiState.selectedTransitionType).coerceAtLeast(0)) {
                TransitionType.entries.forEach { type ->
                    Tab(
                        selected = uiState.selectedTransitionType == type,
                        onClick = { viewModel.setSelectedTransitionType(type) },
                        text = { Text(type.displayName) }
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Duration", style = MaterialTheme.typography.labelLarge)
                listOf(500L, 1000L, 2000L).forEach { ms ->
                    FilterChip(
                        selected = durationMs == ms,
                        onClick = { durationMs = ms },
                        label = { Text("${ms / 1000.0}s") }
                    )
                }
            }

            val clipCount = project.tracks.firstOrNull()?.clips?.size ?: 0
            if (clipCount < 2) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Add at least 2 clips to apply transitions",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TransitionType.entries.toList()) { type ->
                        TransitionCard(
                            type = type,
                            isSelected = uiState.selectedTransitionType == type,
                            durationMs = durationMs,
                            onSelect = { viewModel.setSelectedTransitionType(type) },
                            onApply = { onApplyTransition(type, Duration.ofMillis(durationMs)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransitionCard(
    type: TransitionType,
    isSelected: Boolean,
    durationMs: Long,
    onSelect: () -> Unit,
    onApply: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(type.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${durationMs / 1000.0}s · ${descriptionFor(type)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Button(onClick = onApply) { Text("Apply") }
            } else {
                Button(onClick = onSelect) { Text("Select") }
            }
        }
    }
}

private fun descriptionFor(type: TransitionType): String = when (type) {
    TransitionType.FADE -> "Cross-fade between clips"
    TransitionType.SLIDE -> "Slide-in from the side"
    TransitionType.WIPE -> "Wipe across the frame"
    TransitionType.SPIN -> "Rotating transition"
    TransitionType.MASK -> "Mask reveal"
    TransitionType.DISSOLVE -> "Dissolve blend"
}
