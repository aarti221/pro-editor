package com.lighteditor.app

import android.app.Application
import androidx.multitenancy.runtime.tenancy_mode
import com.lighteditor.app.di.provideLightEditorComponent
import com.lighteditor.app.di.LightEditorComponent
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LightEditorApplication : Application() {

    private lateinit var component: LightEditorComponent

    override fun onCreate() {
        super.onCreate()
        component = DaggerLightEditorComponent.builder()
            .applicationModule(AndroidApplicationModule(this))
            .build()
        component.apply {
            inject(this)
        }
    }

    fun getComponent(): LightEditorComponent = component
}