package com.lighteditor.app.ui.compose.text

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.lighteditor.app.core.models.Clip
import com.lighteditor.app.core.models.TextAnimation
import com.lighteditor.app.core.models.TextPreset
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import kotlin.math.roundToInt

private val TEXT_PRESETS = listOf(
    TextPreset("Title", 48f, 0xFFFFFFFF.toInt(), TextAnimation.FADE_IN),
    TextPreset("Caption", 24f, 0xFFE0E0E0.toInt(), TextAnimation.SLIDE_IN),
    TextPreset("Lower Third", 28f, 0xFFB0B0B0.toInt(), TextAnimation.FADE_IN),
    TextPreset("Sticker", 36f, 0xFFFF00FF.toInt(), TextAnimation.ANIMATED)
)

private val TEXT_COLORS = listOf(
    0xFFFFFFFF.toInt(), // White
    0xFFE0E0E0.toInt(), // Light gray
    0xFFB0B0B0.toInt(), // Gray
    0xFFFF00FF.toInt(), // Magenta/pink
    0xFF00FFFF.toInt(), // Cyan
    0xFFFFF000.toInt()  // Yellow
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextOverlayScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    navController: NavController,
    clip: Clip
) {
    val uiState by viewModel.uiState.collectAsState(initial = VideoEditorViewModel.UiState.INITIAL)
    val presets = remember { TEXT_PRESETS }
    val selectedIndex = presets.indexOfFirst { it.name == uiState.selectedPreset?.name }.coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Text overlay") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Clip: ${clip.videoPath?.substringAfterLast('/') ?: clip.id.take(8)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TabRow(selectedTabIndex = selectedIndex) {
                presets.forEach { preset ->
                    Tab(
                        selected = presets[selectedIndex] == preset,
                        onClick = { viewModel.setSelectedPreset(preset) },
                        text = { Text(preset.name) }
                    )
                }
            }

            // Live preview of the selected style
            val preset = presets[selectedIndex]
            Card(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        uiState.textContent.ifBlank { "Your text here" },
                        fontSize = uiState.textFontSize.sp,
                        color = Color(uiState.textColor)
                    )
                }
            }

            OutlinedTextField(
                value = uiState.textContent,
                onValueChange = { viewModel.setTextContent(it) },
                label = { Text("Text") },
                placeholder = { Text("Enter text") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Font size: ${uiState.textFontSize.roundToInt()}sp")
            Slider(
                value = uiState.textFontSize,
                onValueChange = { viewModel.setTextFontSize(it) },
                valueRange = 8f..96f
            )

            Text("Color", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TEXT_COLORS.forEach { color ->
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(Color(color))
                            .border(
                                if (color == uiState.textColor) 3.dp else 1.dp,
                                if (color == uiState.textColor) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                            .clickable { viewModel.setTextColor(color) }
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.applyTextOverlay()
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply text overlay (${preset.name})")
            }
        }
    }
}
