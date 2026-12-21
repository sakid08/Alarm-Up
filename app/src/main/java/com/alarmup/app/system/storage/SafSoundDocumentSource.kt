package com.alarmup.app.system.storage

import android.content.Context
import androidx.core.net.toUri
import android.provider.OpenableColumns
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.*
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

class SafSoundDocumentSource @Inject constructor(@ApplicationContext context: Context) : SoundDocumentSource {
    private val resolver = context.contentResolver
    private fun uri(doc: SoundDocument) = doc.reference.toUri().also {
        if (it.scheme != "content") throw SoundFailure(SoundError.ACCESS)
    }
    override fun describe(document: SoundDocument): DocumentInfo {
        val fallback = DocumentInfo(document.fallbackName, null)
        val source = uri(document)
        return try {
            val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            resolver.query(source, columns, null, null, null)?.use {
                if (!it.moveToFirst()) return fallback
                val name = it.getColumnIndex(columns[0])
                val size = it.getColumnIndex(columns[1])
                DocumentInfo(
                    if (name < 0) fallback.name else it.getString(name) ?: fallback.name,
                    if (size < 0 || it.isNull(size)) null else it.getLong(size).takeIf { n -> n > 0 },
                )
            } ?: fallback
        } catch (e: CancellationException) { throw e }
        catch (e: SecurityException) { throw SoundFailure(SoundError.ACCESS, e) }
        catch (_: RuntimeException) { fallback }
    }

    override suspend fun <T> read(document: SoundDocument, consume: suspend (InputStream) -> T): T {
        val stream = try {
            resolver.openInputStream(uri(document)) ?: throw SoundFailure(SoundError.ACCESS)
        } catch (e: CancellationException) { throw e }
        catch (e: SoundFailure) { throw e }
        catch (e: Exception) { throw SoundFailure(SoundError.ACCESS, e) }
        return try { stream.use { consume(it) } }
        catch (e: IOException) { throw SoundFailure(SoundError.READ, e) }
        catch (e: SecurityException) { throw SoundFailure(SoundError.ACCESS, e) }
        catch (e: CancellationException) { throw e }
        catch (e: RuntimeException) { throw SoundFailure(SoundError.READ, e) }
    }
}
