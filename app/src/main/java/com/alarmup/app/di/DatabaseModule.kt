package com.alarmup.app.di

import android.content.Context
import androidx.room.Room
import com.alarmup.app.data.local.db.AlarmUpDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AlarmUpDatabase =
        Room.databaseBuilder(context, AlarmUpDatabase::class.java, "alarmup.db").build()
}
