package com.lighteditor.app

import com.lighteditor.app.core.ui.VideoEditorViewModel
import dagger.hilt.android.standalone.HiltAndroidApp

// Desktop entry point - uses Hilt for dependency injection
// In a full desktop setup, would use desktop-specific Hilt module
@HiltAndroidApp // Using Android Hilt for simplicity, desktop would use own DI
fun main() {
    // Create ViewModel with application context
    val appContext = javax.swing.JOptionPane.getRootFrame()?.getToolkit()?.getDesktop()?.getTopLevelWindows()?.first()?.getClass().getClassLoader()?.loadClass("android.content.Context")?.newInstance() ?: throw IllegalStateException("Android context required")

    // For desktop, we'd create a desktop-specific ViewModel
    // This is a placeholder showing the multiplatform approach
    println("Light Editor - Desktop Multiplatform Entry Point")
    println("Shared code runs on: Linux, Windows, macOS via JVM")
    println("Android-specific code runs on Android devices")
}