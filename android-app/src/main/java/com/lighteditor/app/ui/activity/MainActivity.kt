package com.lighteditor.app.ui.activity

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.LightEditorComponent
import com.lighteditor.app.di.LightEditorComponentHolder
import com.lighteditor.app.ui.compose.editor.EditorScreen
import com.lighteditor.app.ui.theme.LightEditorTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: VideoEditorViewModel

    private val importVideoLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (::viewModel.isInitialized) viewModel.onImportResult(uri)
    }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { !it }) {
            Toast.makeText(
                this,
                "Storage permission required to import/export videos",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = VideoEditorViewModel(importVideoLauncher, applicationContext)
        LightEditorComponentHolder.component = LightEditorComponent(viewModel)

        checkStoragePermissions()

        setContent {
            LightEditorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EditorScreen(viewModel = viewModel)
                }
            }
        }
    }

    private fun checkStoragePermissions() {
        val needed = arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) {
            storagePermissionLauncher.launch(needed.toTypedArray())
        }
    }
}
