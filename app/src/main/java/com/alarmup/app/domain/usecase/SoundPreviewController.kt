package com.alarmup.app.domain.usecase

import com.alarmup.app.di.DefaultDispatcher
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.channels.Channel

enum class PreviewPhase { PREPARING, PLAYING, PAUSED }
data class SoundPreviewState(val id: Long, val phase: PreviewPhase)

class SoundPreviewController @Inject constructor(
    private val priority: AlarmPriority,
    private val source: PreviewSource,
    private val player: SoundPreviewPlayer,
    @DefaultDispatcher private val worker: CoroutineDispatcher,
) {
    private class Request(val id: Long, val permit: AlarmPriority.Permit) {
        // Rapid pause/resume must reach Media3 in order, even in the same looper turn.
        val commands = Channel<Boolean>(Channel.UNLIMITED)
    }
    private data class Entry(val request: Request, val phase: PreviewPhase)
    private val current = MutableStateFlow<Entry?>(null)
    private val failure = MutableSharedFlow<SoundError>(extraBufferCapacity = 1)
    val errors = failure.asSharedFlow()
    val blocked = priority.blocked
    val state = current.map { entry -> entry?.let { SoundPreviewState(it.request.id, it.phase) } }
    val id get() = current.value?.request?.id
    private var library: Job? = null

    // UI commands are serialized by the ViewModel. Player events may arrive on the media looper.
    fun toggle(scope: CoroutineScope, id: Long) {
        val entry = current.value
        if (entry != null && entry.request.id == id) {
            val request = entry.request
            if (!priority.valid(request.permit) || entry.phase == PreviewPhase.PREPARING) {
                stop()
                return
            }
            val pause = entry.phase == PreviewPhase.PLAYING
            if (current.compareAndSet(entry, Entry(request,
                    if (pause) PreviewPhase.PAUSED else PreviewPhase.PREPARING))) {
                request.commands.trySend(pause)
            }
            return
        }
        val permit = priority.admit() ?: return
        current.value = Entry(Request(id, permit), PreviewPhase.PREPARING)
        if (library?.isActive != true) library = scope.launch(worker) {
            try {
                player.session {
                    current.map { it?.request }.distinctUntilChanged().collectLatest { request ->
                        if (request != null) runPreview(request)
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { if (isActive) stop(SoundError.PREPARE) }
        }
    }

    private suspend fun PreviewSession.runPreview(request: Request) {
        val permit = request.permit
        val valid = { priority.valid(permit) && current.value?.request === request }
        try {
            coroutineScope {
                val playback = launch {
                    priority.preview(permit) {
                        val name = source.fileName(request.id)
                        val pauses = request.commands.receiveAsFlow().onStart { emit(false) }
                        if (valid()) play(name, valid, pauses) {
                            current.update { old ->
                                if (old?.request === request && old.phase == PreviewPhase.PREPARING &&
                                    valid()) old.copy(phase = PreviewPhase.PLAYING)
                                else old
                            }
                        }
                    }
                }
                val watcher = launch {
                    priority.invalidated(permit)
                    playback.cancel()
                }
                playback.join()
                watcher.cancel()
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            if (valid()) failure.tryEmit((e as? SoundFailure)?.reason ?: SoundError.PREPARE)
        } finally {
            priority.revoke(permit)
            current.update { if (it?.request === request) null else it }
        }
    }

    fun stop(error: SoundError? = null) {
        val request = current.getAndUpdate { null }?.request ?: return
        priority.revoke(request.permit)
        if (error != null) failure.tryEmit(error)
    }

    fun leave() {
        stop()
        library?.cancel()
        library = null
    }
}
