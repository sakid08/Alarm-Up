package com.alarmup.app.domain.gateway

import kotlinx.coroutines.flow.Flow

fun interface PreviewSource {
    suspend fun fileName(id: Long): String
}

fun interface SoundPreviewPlayer {
    suspend fun session(block: suspend PreviewSession.() -> Unit)
}

fun interface PreviewSession {
    suspend fun play(
        fileName: String,
        valid: () -> Boolean,
        paused: Flow<Boolean>,
        playing: () -> Unit,
    )
}
