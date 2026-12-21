package com.alarmup.app.domain.gateway

sealed interface Tone {
    data class Private(val name: String) : Tone
    data object Bundled : Tone
    data object System : Tone
}

enum class PlaybackEvent { PLAYING, PAUSED, ENDED, ERROR }
enum class Focus { GAIN, TRANSIENT, CALL, LOSS }

interface AudioFocus {
    fun request(change: (Focus) -> Unit): Boolean
    fun abandon()
    fun muted(): Boolean
}

interface AudioPlayer : AutoCloseable {
    var volume: Float
    fun play(tone: Tone, loop: Boolean, event: (PlaybackEvent) -> Unit)
    fun pause()
    fun resume()
    fun stop()
}
