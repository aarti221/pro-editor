package com.lighteditor.app.ui.desktop

import com.lighteditor.app.R
import com.lighteditor.app.core.models.*
import com.lighteditor.app.core.ui.VideoEditorViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.*
import javax.swing.*
import java.awt.*
import java.awt.event.*
import javax.swing.border.*
import java.io.File

/**
 * Simple desktop viewer for Linux/Windows using Swing.
 * Uses the same common models and ViewModel logic.
 */
class DesktopViewer(
    viewModel: VideoEditorViewModel
) {
    private val frame: JFrame = JFrame("Light Editor - Desktop")
    private val panel: JPanel = JPanel()
    private val textArea: JTextArea = JTextArea()

    init {
        // Configure frame
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE)
        frame.setSize(1200, 800)
        frame.setLocationRelativeTo(null)
        frame.setLayout BorderLayout()

        // Configure panel
        panel.layout = BorderLayout()
        panel.background = Color.WHITE

        // Status bar
        val statusBar = JLabel("Light Editor - Ready | Project: ${viewModel.project.value.name}")
        statusBar.background = Color.LIGHT_GRAY
        statusBar.foreground = Color.BLACK
        statusBar.preferredSize = Dimension(1200, 25)
        frame.add(statusBar, BorderLayout.NORTH)

        // Main content area
        textArea.editable = false
        textArea.background = Color.WHITE
        textArea.foreground = Color.BLACK
        textArea.font = Font("Monospaced", Font.PLAIN, 12)
        val scrollPane = JScrollPane(textArea)
        panel.add(scrollPane, BorderLayout.CENTER)

        // Toolbar area
        val toolbar = JPanel()
        toolbar.background = Color.DARK_GRAY
        toolbar.foreground = Color.WHITE
        toolbar.preferredSize = Dimension(1200, 40)

        // Buttons
        val importBtn = JButton("Import Video")
        importBtn.background = Color.BLUE
        importBtn.foreground = Color.WHITE
        importBtn.addActionListener { _ ->
            // Trigger video import via ViewModel
            viewModel.importVideo()
            textArea.text += "Import video initiated\n"
        }

        val exportBtn = JButton("Export Video")
        exportBtn.background = Color.GREEN
        exportBtn.foreground = Color.WHITE
        exportBtn.addActionListener { _ ->
            // Trigger export via ViewModel
            viewModel.exportProject()
            textArea.text += "Export initiated\n"
        }

        toolbar.add(importBtn)
        toolbar.add(Box.createRigidArea(Dimension(10, 0)))
        toolbar.add(exportBtn)

        panel.add(toolbar, BorderLayout.SOUTH)

        frame.add(panel)
        frame.isVisible = true

        // Log ViewModel state changes
        viewModel.uiState.collect { uiState ->
            if (uiState.isImporting) {
                textArea.text += "Importing video...\n"
            }
            if (uiState.isExporting) {
                textArea.text += "Exporting video...\n"
            }
        }
    }
}