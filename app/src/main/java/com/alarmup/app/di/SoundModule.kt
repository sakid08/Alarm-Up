package com.alarmup.app.di

import com.alarmup.app.data.repository.SoundLibraryManager
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.SoundRepository
import com.alarmup.app.system.audio.Media3AudioInspector
import com.alarmup.app.system.audio.Media3SoundPreviewPlayer
import com.alarmup.app.system.storage.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SoundModule {
    @Binds abstract fun sounds(manager: SoundLibraryManager): SoundRepository
    @Binds abstract fun sourceFiles(manager: SoundLibraryManager): PreviewSource
    @Binds abstract fun previews(player: Media3SoundPreviewPlayer): SoundPreviewPlayer
    @Binds abstract fun files(store: PrivateSoundFileStore): SoundFileStore
    @Binds abstract fun source(source: SafSoundDocumentSource): SoundDocumentSource
    @Binds abstract fun inspector(inspector: Media3AudioInspector): AudioInspector
}
