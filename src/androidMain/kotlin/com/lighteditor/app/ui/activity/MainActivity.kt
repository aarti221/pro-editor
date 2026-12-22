package com.lighteditor.app.ui.activity

import androidx.activity.ComponentActivity
import androidx.activity.compose.SetContent
import androidx.compose.foundation.layout.*;
import androidx.compose.material3.*;
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.lighteditor.app.R
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.core.models.*
import androidx.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPoint
import dagger.hilt.android.EntryPointSelector
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.HiltView
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts

@HiltAndroidApp
@SetContent(R.layout.activity_main)
class MainActivity : ComponentActivity() {

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            // ViewModel will handle the import result
            // This is simplified - in a full implementation,
            // we'd pass the URI through the ViewModel
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Hilt setup
            val viewModel: VideoEditorViewModel = hiltViewModel()

            // Initialize with a video import
            viewModel.importVideo()

        }
    }
}