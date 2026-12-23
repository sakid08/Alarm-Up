package com.alarmup.app.system

import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import com.alarmup.app.MainActivity
import com.alarmup.app.domain.usecase.PreviewPhase
import com.alarmup.app.domain.usecase.SoundFilter
import org.junit.Test

@SdkSuppress(minSdkVersion = 29)
class SoundPreviewTest {
    @Test fun realPlayerPausesResumesAndStopsWhenFiltered() {
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            PreviewFixture(activity).use { sample ->
                sample.start()
                sample.toggle(PreviewPhase.PAUSED)
                sample.toggle(PreviewPhase.PLAYING)
                activity.onActivity { sample.vm.filter(SoundFilter("invisible")) }
                sample.awaitPhase(null)
                activity.onActivity { sample.vm.filter(SoundFilter()) }
            }
        }
    }
}
