package com.lighteditor.app.ui.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import androidx.core.view.requestUnfocus
import com.lighteditor.app.R
import com.lighteditor.app.core.ui.VideoEditorViewModel
import com.lighteditor.app.di.provideLightEditorComponent
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.lifecycleComponent
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: VideoEditorViewModel by viewModel()

    // Permission handling
    private val requestPermissionLauncher = registerForActivityRequest(
        ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (!granted) {
            Toast.makeText(
                localContext,
                "Storage permission required to import/export videos",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Activity result launcher for video import
    private val importVideoLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        viewModel.onImportResult(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check permissions
        checkStoragePermissions()

        setContent {
            LightEditorTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EditorScreen()
                }
            }
        }
    }

    private fun checkStoragePermissions() {
        val writePermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
        val readPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_EXTERNAL_STORAGE
        )

        if (writePermission == PackageManager.PERMISSION_GRANTED &&
            readPermission == PackageManager.PERMISSION_GRANTED) {
            // Permissions already granted
            return
        }

        // Request permissions
        val needRequest = mutableListOf<Boolean>()
        if (writePermission != PackageManager.PERMISSION_GRANTED) needRequest.add(true)
        if (readPermission != PackageManager.PERMISSION_GRANTED) needRequest.add(true)

        if (needRequest.isEmpty()) return

        // Android 12+ uses MANAGE_EXTERNAL_STORAGE for certain operations
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            requestPermissionLauncher.launch(
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        } else {
            requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    private val localContext: LocalContext
        get() = LocalContext.current
}