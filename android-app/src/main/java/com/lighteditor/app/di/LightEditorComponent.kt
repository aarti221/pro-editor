package com.lighteditor.app.di

import com.lighteditor.app.core.ui.VideoEditorViewModel

/**
 * Minimal holder for the single shared [VideoEditorViewModel].
 * Set once from MainActivity before composition starts; screens read it via
 * [provideLightEditorComponent]. (Replaces the previous non-existent Dagger setup.)
 */
class LightEditorComponent(val viewModel: VideoEditorViewModel)

object LightEditorComponentHolder {
    lateinit var component: LightEditorComponent
}

fun provideLightEditorComponent(): LightEditorComponent = LightEditorComponentHolder.component
