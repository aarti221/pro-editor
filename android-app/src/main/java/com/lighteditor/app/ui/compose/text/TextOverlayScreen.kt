package com.lighteditor.app.ui.compose.text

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
import androidx.navigation.NavController
import androidx.navigation.compose.composable

@Composable
fun TextOverlayScreen(
    viewModel: VideoEditorViewModel = provideLightEditorComponent().viewModel,
    navController: NavController,
    clip: Clip
) {
    val uiState by viewModel.uiState.collectAsState()
    val textPresets = remember {
        listOf(
            TextPreset(name: "Title", fontSize: 48f, color: 0xFFFFFFFF, animation: FadeIn()),
            TextPreset(name: "Caption", fontSize: 24f, color: 0xFFE0E0E0, animation: SlideIn()),
            TextPreset(name: "Lower Third", fontSize: 28f, color: 0xFFB0B0B0, animation: FadeIn()),
            TextPreset(name: "Sticker", fontSize: 36f, color: 0xFFFF00FF, animation: BounceIn())
        )
    }

    MaterialTheme {
        Scaffold(
            scaffoldState = rememberScaffoldState(),
            topBar = {
                TopAppBar(
                    title = { Text("Text") },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Back,
                            contentDescription = "Back",
                            onClick = { navController.popBackStack() }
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
                // Text preset selector
                TabRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = Padding(horizontal = 4.dp),
                    tabs = {
                        textPresets.forEach { preset ->
                            Tab(
                                selected = uiState.selectedPreset == preset,
                                onClick = {
                                    viewModel.selectedPreset = preset
                                }
                            ) {
                                Text(preset.name)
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

                // Text preview and editor
                if (uiState.selectedPreset != null) {
                    val preset = uiState.selectedPreset!!

                    // Text preview card
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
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
            // Text preview
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(60.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "Your text here",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2
                )
            }

            Spacer(Modifier.width(8.dp))

            // Text options
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                // Text content input area
                OutlinedTextField(
                    value = uiState.textContent?.let { it.text } ?: "",
                    onValueChange = { newText ->
                        viewModel.setTextContent(TextContent(text = newText))
                    },
                    label = { Text("Text") },
                    placeholder = { Text("Enter text") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Font size slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${preset.fontSize.round()}sp",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(50.dp)
                    )
                    Slider(
                        value = uiState.textFontSize.coerceIn(12f, 72f),
                        onValueChange = { viewModel.setTextFontSize(it) },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${uiState.textFontSize.round()}sp",
                        style = MaterialTheme.typography.caption
                    )
                }

                // Text color selector
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Color",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PillColors(
                        preset.color,
                        onColorSelected = { color ->
                            viewModel.setTextColor(color)
                        }
                    )
                }

                // Apply button
                OutlinedButton(
                    onClick = {
                        // Apply text overlay to clip
                        // TODO: Implement text overlay application
                        Toast.makeText(
                            applicationContext!!,
                            "Text overlay applied: ${preset.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                        navController.popBackStack()
                    }
                ) {
                    Text("Apply")
                }
            }
        }
    }

    // Text preset definitions
    @Composable
    fun TextPreset(
        val name: String,
        val fontSize: Float,
        val color: Int,
        val animation: TextAnimation
    )

    @Composable
    fun PillColors(
        val selectedColor: Int,
        onColorSelected: (Int) -> Unit
    ) {
        val colors = intArrayOf(
            0xFFFFFFFF, // White
            0xFFE0E0E0, // Light gray
            0xFFB0B0B0, // Gray
            0xFFFF00FF, // Magenta/pink
            0xFF00FFFF, // Cyan
            0xFFFFF000  // Yellow
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = ArrangementEvenly
        ) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(30.dp)
                        .background(color)
                        .border(2.dp, if (color == selectedColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        .clickable(modifier = Modifier.pointerInput { }) {
                            onColorSelected(color)
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun OutlinedTextField(
        value: String,
        onValueChange: (String) -> Unit,
        label: @Composable (@ComposeMaterial3TextField) -> Unit,
        placeholder: @Composable (@ComposeMaterial3TextField) -> Unit,
        modifier: Modifier = Modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            modifier = modifier
        )
    }
}

@Composable
fun TextAnimationPreview(animation: TextAnimation) {
    when (animation) {
        is FadeIn -> {
            Text(
                text: "Sample text",
                animateFloatAsOffsetY(
                    target = 0f,
                    animation = tween(500, easing = LinearOutInEasing())
                )
            )
        }
        is SlideIn -> {
            Text(
                text: "Sample text",
                animateFloatAsOffsetY(
                    target = 0f,
                    animation = tween(500, easing = LinearOutInEasing()).plusDelay(200)
                )
            )
        }
        is BounceIn -> {
            Text(
                text: "Sample text",
                animateFloatAsOffsetY(
                    target = 0f,
                    animation = spring(stiffness = 150, damping = 30)
                )
            )
        }
    }
}

data class TextContent(
    val text: String,
    val fontSize: Float = 24f,
    val color: Int = 0xFFFFFFFF,
    val animation: TextAnimation = FadeIn()
)

enum class TextAnimation {
    FadeIn, SlideIn, BounceIn
}