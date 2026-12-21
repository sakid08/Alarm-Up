package com.alarmup.app.domain.gateway

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceStatus @Inject constructor() {
    private val current = MutableStateFlow(false)
    val running = current.asStateFlow()
    fun update(value: Boolean) { current.value = value }
}
