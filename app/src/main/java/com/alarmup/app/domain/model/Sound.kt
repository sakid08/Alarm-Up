package com.alarmup.app.domain.model

import java.text.Normalizer
import java.text.BreakIterator
import java.util.Locale

const val MAX_SOUND_BYTES = 30_000_000L
enum class SoundFormat { MP3, WAV, OGG, FLAC, M4A }
data class Sound(
    val id: Long, val name: String, val format: String, val durationMs: Long,
    val available: Boolean, val isFavorite: Boolean = false,
    val sizeBytes: Long = 0, val createdAt: Long = 0,
)
data class AudioInfo(val format: SoundFormat, val durationMs: Long)
enum class SoundError { ACCESS, READ, EMPTY, LARGE, FORMAT, VIDEO, INCOMPATIBLE, DURATION, PREPARE, FOCUS, TIMEOUT, SPACE, STORAGE, DATABASE, NAME, MISSING }
class SoundFailure(val reason: SoundError, cause: Throwable? = null) : Exception(reason.name, cause)

object SoundNames {
    private val extension = Regex("(?i)\\.(mp3|wav|ogg|flac|m4a)$")
    private val controls = Regex("[\\p{Cc}\\p{Zl}\\p{Zp}]")

    fun normalize(raw: String, imported: Boolean = false): String? {
        val clean = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (!imported && controls.containsMatchIn(clean)) return null
        val base = controls.replace(clean, " ").trim()
        val name = if (imported && base.lastIndexOf('.') > 0) base.substringBeforeLast('.').trim()
            else base.replace(extension, "").trim()
        if (name.isBlank()) return null
        val matcher = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(name) }
        repeat(100) { if (matcher.next() == BreakIterator.DONE) return name }
        return when {
            matcher.current() == name.length -> name
            imported -> name.substring(0, matcher.current()).trimEnd()
            else -> null
        }
    }
}
