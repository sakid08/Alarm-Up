package com.alarmup.app.di

import com.alarmup.app.data.repository.AlarmRepositoryImpl
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.TimeZoneProvider
import com.alarmup.app.system.scheduler.*
import com.alarmup.app.system.permission.PermissionManager
import com.alarmup.app.system.playback.*
import dagger.*
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
abstract class AlarmModule {
    @Binds abstract fun engine(impl: AlarmScheduler): AlarmEngine
    @Binds abstract fun gateway(impl: AlarmClockGatewayImpl): AlarmClockGateway
    @Binds abstract fun inspector(impl: PermissionManager): PermissionInspector
    @Binds abstract fun permissions(impl: PermissionManager): PermissionChecker
    @Binds abstract fun focus(impl: AndroidAudioFocus): AudioFocus
    @Binds abstract fun vibrator(impl: VibrationManager): VibratorGateway
    @Binds abstract fun elapsed(impl: AndroidPlaybackTime): PlaybackTime
    @Binds abstract fun player(impl: Media3AudioPlayer): AudioPlayer
    @Binds abstract fun repository(impl: AlarmRepositoryImpl): AlarmRepository

    companion object {
        @Provides fun zones() = TimeZoneProvider { ZoneId.systemDefault() }
    }
}
