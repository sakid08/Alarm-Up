package com.alarmup.app.domain.usecase

import com.alarmup.app.domain.model.Sound
import java.text.Normalizer
import java.util.Locale

data class SoundFilter(val query: String = "", val favoritesOnly: Boolean = false)

class FilterSounds(sounds: List<Sound>) {
    private val entries = sounds.map { it to key(it.name) }

    operator fun invoke(filter: SoundFilter): List<Sound> {
        val term = key(filter.query.trim())
        return entries.mapNotNull { (sound, name) ->
            sound.takeIf { (!filter.favoritesOnly || sound.isFavorite) && term in name }
        }
    }

    private fun key(value: String): String {
        val decomposed = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return buildString {
            var base = ' '
            for (ch in decomposed) {
                if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) {
                    if (base == 'n' && ch == '\u0303') {
                        set(length - 1, 'ñ')
                        continue
                    }
                    if (base in 'a'..'z' && ch in "\u0300\u0301\u0302\u0303\u0308\u030a\u0327") continue
                } else base = ch
                append(ch)
            }
        }
    }
}
