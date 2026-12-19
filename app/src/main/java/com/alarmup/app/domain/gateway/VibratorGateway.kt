package com.alarmup.app.domain.gateway

interface VibratorGateway {
    fun hasAmplitudeControl(): Boolean
    fun vibrate(timings: LongArray, amplitudes: IntArray?, repeatIndex: Int)
    fun cancel()
}
