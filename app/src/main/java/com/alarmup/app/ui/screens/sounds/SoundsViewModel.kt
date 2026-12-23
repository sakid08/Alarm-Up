package com.alarmup.app.ui.screens.sounds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.SoundRepository
import com.alarmup.app.domain.usecase.*
import com.alarmup.app.di.DefaultDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class SoundsUiState(
    val sounds: List<Sound>? = null,
    val filter: SoundFilter = SoundFilter(),
    val libraryEmpty: Boolean = sounds?.isEmpty() == true,
    val error: SoundError? = null,
    val progress: ImportProgress? = null,
    val running: Boolean = false,
    val preview: SoundPreviewState? = null,
    val blocked: Boolean = false,
    val cancelled: Boolean = false,
)

@HiltViewModel
class SoundsViewModel @Inject constructor(
    private val library: SoundRepository, private val importer: ImportSounds,
    @DefaultDispatcher private val worker: CoroutineDispatcher,
    private val controller: SoundPreviewController,
) : ViewModel() {
    private val filters = MutableStateFlow(SoundFilter())
    private val mutable = MutableStateFlow(SoundsUiState())
    val state = mutable.asStateFlow()
    private var batch: Job? = null
    private var observation: Job? = null

    init {
        viewModelScope.launch { controller.state.collect { preview -> mutable.update { it.copy(preview = preview) } } }
        viewModelScope.launch(worker) { controller.blocked.collect { blocked -> mutable.update { it.copy(blocked = blocked) } } }
        viewModelScope.launch { controller.errors.collect { error -> mutable.update { it.copy(error = error) } } }
    }

    fun toggle(id: Long) {
        val ui = state.value
        if (!ui.running && ui.sounds?.any { it.id == id && it.available } == true) {
            controller.toggle(viewModelScope, id)
        }
    }

    fun stopPreview() = controller.stop()
    fun leave() = controller.leave()
    override fun onCleared() = leave()

    fun visit() {
        if (observation?.isActive != true) observation = viewModelScope.launch {
            library.observe()
                .map { FilterSounds(it) to it.isEmpty() }
                .combine(filters) { (index, empty), filter -> Triple(index(filter), empty, filter) }
                .flowOn(worker)
                .catch { stopPreview(); mutable.update { it.copy(error = SoundError.DATABASE) } }
                .collect { (list, empty, filter) ->
                    if (filter == filters.value) {
                        controller.id?.let { id ->
                            if (list.none { it.id == id && it.available }) stopPreview()
                        }
                        mutable.update { it.copy(sounds = list, libraryEmpty = empty) }
                    }
                }
        }
        action { library.recover() }
    }

    fun import(documents: List<SoundDocument>) {
        if (documents.isEmpty() || batch?.isActive == true) return
        stopPreview()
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

    fun filter(value: SoundFilter) {
        mutable.update { it.copy(filter = value) }
        filters.value = value
    }

    fun favorite(id: Long) = action { library.toggleFavorite(id) }
    fun cancel() { batch?.cancel() }
    fun dismiss() { mutable.update { it.copy(error = null, progress = if (it.running) it.progress else null) } }
    fun rename(id: Long, name: String) = action { library.rename(id, name) }
    fun delete(id: Long) = action {
        if (controller.id == id) stopPreview()
        library.delete(id)
    }

    private fun action(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try { operation() }
            catch (e: SoundFailure) { mutable.update { it.copy(error = e.reason) } }
        }
    }
}
