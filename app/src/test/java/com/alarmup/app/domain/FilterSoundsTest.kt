package com.alarmup.app.domain

import com.alarmup.app.domain.model.Sound
import com.alarmup.app.domain.usecase.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.system.measureNanoTime

class FilterSoundsTest {
    @Test fun unicodeLiteralAndCombined() {
        val names = listOf("MÚSICA 🎵", "Mu\u0301sica 100%", "manana", "MAN\u0303ANA", "pingüino_東京")
        val sounds = names.mapIndexed { i, n -> Sound(i.toLong(), n, "MP3", 10, true, i == 1) }
        val filter = FilterSounds(sounds)
        fun matches(q: String, favorites: Boolean = false) = filter(SoundFilter(q, favorites)).map { it.name }
        assertEquals(names.take(2), matches("Usic"))
        assertEquals(listOf(names[1]), matches("música", true))
        assertEquals(listOf(names[1]), matches("%"))
        assertEquals(listOf(names[2]), matches("nana"))
        assertEquals(listOf(names[3]), matches("mañana"))
        assertEquals(listOf(names.last()), matches("guino_東"))
        assertEquals(listOf(names.last()), matches("_"))
        assertEquals(listOf(names.first()), matches("🎵"))
        assertTrue(matches("🎵", true).isEmpty())
        assertEquals(names, matches(" "))
    }

    @Test fun scaling() {
        for (count in listOf(0, 10, 100, 1000, 10000)) {
            val rows = List(count) { Sound(it.toLong(), "Música número $it", "OGG", 1000, true, it % 2 == 0) }
            lateinit var filter: FilterSounds
            val build = measureNanoTime { filter = FilterSounds(rows) }
            val query = SoundFilter("musica NUMERO", true)
            repeat(5) { filter(query) }
            val samples = List(21) {
                measureNanoTime { assertEquals(count / 2, filter(query).size) }
            }
            println("FilterBench count=$count buildNs=$build medianNs=${samples.sorted()[10]}")
        }
    }
}
