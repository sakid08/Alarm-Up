package com.alarmup.app.system.storage

import com.alarmup.app.domain.model.*
import java.io.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class SoundCopyTest {
    @Test fun boundaries() = runTest {
        for (length in listOf(0, 29_999_999, 30_000_000, 30_000_001)) {
            var remaining = length
            val input = object : InputStream() {
                override fun read(): Int = error("Unexpected single read")
                override fun read(b: ByteArray, off: Int, len: Int): Int =
                    if (remaining == 0) -1 else minOf(remaining, len).also { remaining -= it }
            }
            var written = 0L
            val output = object : OutputStream() {
                override fun write(b: Int) = error("Unexpected single write")
                override fun write(b: ByteArray, off: Int, len: Int) { written += len }
            }
            val failure = try { copySound(input, output) {}; null } catch (e: SoundFailure) { e.reason }
            assertEquals(when (length) {
                0 -> SoundError.EMPTY
                30_000_001 -> SoundError.LARGE
                else -> null
            }, failure)
            assertTrue(written <= MAX_SOUND_BYTES)
            if (failure == null) assertEquals(length.toLong(), written)
        }
    }
}
