package com.alarmup.app.ui.screens.sounds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.SoundRepository
import com.alarmup.app.domain.usecase.ImportSounds
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class SoundsUiState(
    val sounds: List<Sound>? = null,
    val error: SoundError? = null,
    val progress: ImportProgress? = null,
    val running: Boolean = false,
    val cancelled: Boolean = false,
)

@HiltViewModel
class SoundsViewModel @Inject constructor(
    private val library: SoundRepository, private val importer: ImportSounds,
) : ViewModel() {
    private val mutable = MutableStateFlow(SoundsUiState())
    val state = mutable.asStateFlow()
    private var batch: Job? = null
    private var observation: Job? = null

    fun visit() {
        if (observation?.isActive != true) observation = viewModelScope.launch {
            library.observe().catch { mutable.update { it.copy(error = SoundError.DATABASE) } }
                .collect { list -> mutable.update { it.copy(sounds = list) } }
        }
        action { library.recover() }
    }

    fun import(documents: List<SoundDocument>) {
        if (documents.isEmpty() || batch?.isActive == true) return
        mutable.update { it.copy(progress = ImportProgress(documents.size), running = true, cancelled = false) }
        batch = viewModelScope.launch {
            try {
                importer(documents) { result -> mutable.update { it.copy(progress = result) } }
            } catch (e: CancellationException) {
                mutable.update { it.copy(cancelled = true) }
                throw e
            } finally {
                mutable.update { it.copy(running = false) }
            }
        }
    }

    fun cancel() { batch?.cancel() }
    fun dismiss() { mutable.update { it.copy(error = null, progress = if (it.running) it.progress else null) } }
    fun rename(id: Long, name: String) = action { library.rename(id, name) }
    fun delete(id: Long) = action { library.delete(id) }

    private fun action(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try { operation() }
            catch (e: SoundFailure) { mutable.update { it.copy(error = e.reason) } }
        }
    }
}
