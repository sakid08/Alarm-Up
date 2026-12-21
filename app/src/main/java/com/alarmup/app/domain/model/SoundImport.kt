package com.alarmup.app.domain.model

data class SoundDocument(val reference: String, val fallbackName: String)
data class ImportIssue(val name: String, val reason: SoundError)
data class ImportProgress(
    val total: Int,
    val accepted: Int = 0,
    val issues: List<ImportIssue> = emptyList(),
    val current: String? = null,
    val declaredBytes: Long? = null,
    val bytes: Long = 0,
) {
    val processed get() = accepted + issues.size
}
