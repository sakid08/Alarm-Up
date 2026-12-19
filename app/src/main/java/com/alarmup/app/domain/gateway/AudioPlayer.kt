package com.alarmup.app.domain.gateway

interface AudioPlayer : AutoCloseable {
    var volume: Float
    fun play(fileName: String?, loop: Boolean, onError: (Throwable) -> Unit)
    fun pause()
    fun resume()
    fun stop()
}
