package com.lighteditor.app.di

import com.lighteditor.app.LightEditorApplication
import dagger.Module
import dagger.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Singleton

@Module
@Singleton
class AndroidApplicationModule(private val application: LightEditorApplication) {

    @Provides
    @Singleton
    fun provideContext(): android.content.Context = application

    @Provides
    @Singleton
    fun provideCoroutineScope(): CoroutineScope = withContext(Dispatchers.Main) {
        kotlinx.coroutines.async {
            // Scope will be used for background operations
        }.await()
    }
}