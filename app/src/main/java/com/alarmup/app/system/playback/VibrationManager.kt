package com.alarmup.app.system.playback

import android.content.Context
import android.os.*
import com.alarmup.app.domain.gateway.VibratorGateway
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class VibrationManager @Inject constructor(@ApplicationContext context: Context) : VibratorGateway {
    private val device = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
        else context.getSystemService(Vibrator::class.java)

    override fun hasAmplitudeControl() = device.hasAmplitudeControl()
    override fun vibrate(timings: LongArray, amplitudes: IntArray?, repeatIndex: Int) {
        val effect = if (amplitudes == null) VibrationEffect.createWaveform(timings, repeatIndex)
            else VibrationEffect.createWaveform(timings, amplitudes, repeatIndex)
        if (Build.VERSION.SDK_INT >= 33) device.vibrate(effect, VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_ALARM).build())
        else device.vibrate(effect, alarmAttributes)
    }
    override fun cancel() = device.cancel()
}
