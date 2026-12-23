package com.alarmup.app.ui

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.SoundRepository
import com.alarmup.app.domain.usecase.*
import com.alarmup.app.ui.screens.sounds.SoundsViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundsViewModelTest {
    @Test fun failedWriteDoesNotConfirmFavoriteOrRescanOnQuery() = runTest {
        val worker = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(worker)
        try {
            val sound = Sound(1, "Mañana", "WAV", 1000, false)
            var observations = 0
            val library = object : SoundRepository {
                override fun observe() = flow {
                    observations++
                    emit(listOf(sound))
                }
                override suspend fun toggleFavorite(id: Long) = throw SoundFailure(SoundError.DATABASE)
                override suspend fun recover() = Unit
                override suspend fun rename(id: Long, name: String) = error("Unexpected rename")
                override suspend fun delete(id: Long) = error("Unexpected delete")
                override suspend fun import(document: SoundDocument, progress: (String, Long?, Long) -> Unit) =
                    error("Unexpected import")
            }
            val gate = AlarmPriority()
            val controller = SoundPreviewController(gate, PreviewSource { error("Unexpected source") },
                SoundPreviewPlayer { error("Unexpected preview") }, worker)
            val vm = SoundsViewModel(library, ImportSounds(library, gate), worker, controller)
            vm.visit()
            runCurrent()
            vm.favorite(1)
            runCurrent()
            assertEquals(SoundError.DATABASE, vm.state.value.error)
            assertEquals(sound, vm.state.value.sounds!!.single())
            vm.filter(SoundFilter("MANANA"))
            runCurrent()
            assertTrue(vm.state.value.sounds!!.isEmpty())
            vm.filter(SoundFilter("MAÑ"))
            runCurrent()
            assertEquals(sound, vm.state.value.sounds!!.single())
            assertEquals(1, observations)
            vm.viewModelScope.cancel()
        } finally { Dispatchers.resetMain() }
    }
}
