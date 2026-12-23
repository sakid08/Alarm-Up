package com.alarmup.app.domain.usecase

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.SoundRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class ImportSounds @Inject constructor(
    private val sounds: SoundRepository,
    private val priority: AlarmPriority,
) {
    private val batches = Mutex()

    suspend operator fun invoke(documents: List<SoundDocument>, report: (ImportProgress) -> Unit) =
        batches.withLock { priority.importing { importBatch(documents, report) } }

    private suspend fun importBatch(documents: List<SoundDocument>, report: (ImportProgress) -> Unit) {
        var state = ImportProgress(documents.size)
        for (document in documents) {
            currentCoroutineContext().ensureActive()
            var name = document.fallbackName
            var last = -1L
            try {
                sounds.import(document) { title, size, bytes ->
                    name = title
                    if (bytes == 0L || bytes - last >= 256 * 1024 || bytes == size) {
                        last = bytes
                        report(state.copy(current = title, declaredBytes = size, bytes = bytes))
                    }
                }
                state = state.copy(accepted = state.accepted + 1)
            } catch (e: SoundFailure) {
                state = state.copy(issues = state.issues + ImportIssue(name, e.reason))
                if (e.reason in setOf(SoundError.SPACE, SoundError.STORAGE, SoundError.DATABASE)) {
                    report(state)
                    break
                }
            }
            report(state)
        }
    }
}
