package com.lighteditor.app.di

import com.lighteditor.app.LightEditorApplication
import dagger.Component
import javax.inject.Singleton

@Singleton
@Component(
    modules = [AndroidApplicationModule.class]
)
interface LightEditorComponent {

    fun inject(activity: MainActivity)

    fun inject(application: LightEditorApplication)
}