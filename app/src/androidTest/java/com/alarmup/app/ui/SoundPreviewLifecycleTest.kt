package com.alarmup.app.ui

import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.filters.SdkSuppress
import com.alarmup.app.MainActivity
import com.alarmup.app.domain.usecase.PreviewPhase
import com.alarmup.app.system.PreviewFixture
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 29)
class SoundPreviewLifecycleTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun openSounds() {
        rule.onNode(hasText("Sonidos") and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Favoritos").assertExists()
    }

    @Test fun focusLossStopsAndGainNeverResumes() {
        openSounds()
        PreviewFixture(rule.activityRule.scenario).use { sample ->
            sample.start()
            val audio = rule.activity.getSystemService(AudioManager::class.java)
            val other = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setOnAudioFocusChangeListener { }.build()
            assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, audio.requestAudioFocus(other))
            try {
                sample.awaitPhase(null)
            } finally { audio.abandonAudioFocusRequest(other) }
            rule.waitForIdle()
            assertNull(sample.vm.state.value.preview)
        }
    }

    @Test fun rotationKeepsPausedSessionAndLeavingStops() {
        val scenario = rule.activityRule.scenario
        openSounds()
        PreviewFixture(scenario).use { sample ->
            sample.start()
            sample.toggle(PreviewPhase.PAUSED)
            scenario.recreate()
            rule.waitForIdle()
            assertEquals(PreviewPhase.PAUSED, sample.vm.state.value.preview?.phase)
            rule.onNodeWithText("Favoritos").assertExists()
            sample.toggle(PreviewPhase.PLAYING)
            scenario.moveToState(Lifecycle.State.CREATED)
            sample.awaitPhase(null)
            scenario.moveToState(Lifecycle.State.RESUMED)
            rule.waitForIdle()
            assertNull(sample.vm.state.value.preview)
            sample.toggle(PreviewPhase.PLAYING)
            val alarms = rule.onNode(hasText("Alarmas") and hasClickAction())
            alarms.performScrollTo().performClick()
            // Advance the Compose test clock through animateScrollToPage before awaiting the flow.
            rule.waitForIdle()
            alarms.assertIsSelected()
            rule.onNodeWithText("Favoritos").assertDoesNotExist()
            sample.awaitPhase(null)
        }
    }
}
