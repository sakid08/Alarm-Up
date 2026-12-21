package com.alarmup.app.domain.gateway

import com.alarmup.app.domain.model.*
import java.io.InputStream

data class DocumentInfo(val name: String, val size: Long?)
interface SoundDocumentSource {
    fun describe(document: SoundDocument): DocumentInfo
    suspend fun <T> read(document: SoundDocument, consume: suspend (InputStream) -> T): T
}

interface SoundFileStore {
    suspend fun stage(uuid: String, input: InputStream, progress: (Long) -> Unit): Long
    fun commit(uuid: String, format: SoundFormat): String
    fun discard(uuid: String)
    fun exists(fileName: String): Boolean
    fun remove(fileName: String)
    suspend fun recover(registered: Set<String>)
}

interface AudioInspector {
    suspend fun inspect(uuid: String): AudioInfo
}
