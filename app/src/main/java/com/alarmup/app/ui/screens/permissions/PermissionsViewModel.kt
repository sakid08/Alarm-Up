package com.alarmup.app.ui.screens.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.PreferencesRepository
import com.alarmup.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    private val inspector: PermissionInspector,
    private val status: GetPermissionStatus,
    private val policy: ResolvePermissionAction,
    private val preferences: PreferencesRepository,
    private val engine: AlarmEngine,
    service: ServiceStatus,
) : ViewModel() {
    val running = service.running
    private val current = MutableStateFlow<PermissionReport?>(null)
    val report = current.asStateFlow()
    private val dialog = MutableStateFlow<PermissionPrompt?>(null)
    val prompt = dialog.asStateFlow()
    private val failure = MutableStateFlow(false)
    val error = failure.asStateFlow()
    private var pending: (() -> Unit)? = null
    private var awaiting = false
    private var previousExact: Boolean? = null

    fun refresh(force: Boolean = false) {
        val value = runCatching { status(inspector.inspect()) }.getOrElse {
            failure.value = true
            current.value = null
            return
        }
        current.value = value
        val exact = value.facts.access.exact
        if (force || previousExact != exact) {
            previousExact = exact
            viewModelScope.launch {
                try { engine.reconcile(if (force) Recovery.NORMAL else Recovery.ACCESS) }
                catch (_: Exception) { previousExact = null; failure.value = true }
            }
        }
    }

    fun beforeSchedule(action: () -> Unit) {
        if (pending != null || awaiting || dialog.value != null) return
        refresh()
        val value = current.value ?: return
        pending = action
        viewModelScope.launch {
            val prefs = runCatching { preferences.preferences.first() }.getOrElse {
                failure.value = true
                pending = null
                return@launch
            }
            val next = policy.contextual(value, prefs)
            if (next == null) continueAction() else show(next)
        }
    }

    fun voluntary(action: PermissionAction) {
        if (awaiting || pending != null || dialog.value != null) return
        current.value?.let { show(policy.voluntary(action, it)) }
    }

    private fun show(value: PermissionPrompt) {
        dialog.value = value
        val names = listOfNotNull(value.action?.name,
            PermissionAction.FULL.name.takeIf { value.missingFull || value.limited }).toSet()
        if (names.isNotEmpty()) viewModelScope.launch {
            runCatching { preferences.update { it.copy(explained = it.explained + names) } }
                .onFailure { failure.value = true }
        }
    }

    fun dismiss() {
        dialog.value = null
        pending = null
    }

    private fun continueAction() {
        val run = pending
        pending = null
        run?.invoke()
    }

    fun proceed() {
        if (dialog.value == null) return
        dialog.value = null
        continueAction()
    }

    fun request(launch: (PermissionAction) -> Unit) {
        val action = dialog.value?.action ?: return
        dialog.value = null
        awaiting = true
        viewModelScope.launch {
            runCatching { preferences.update { it.copy(attempted = it.attempted + action.name) } }
                .onFailure { failure.value = true }
        }
        launch(action)
    }

    fun returned(opened: Boolean) {
        if (!awaiting) return
        awaiting = false
        refresh()
        if (!opened || current.value == null) {
            failure.value = true
            pending = null
        } else continueAction()
    }

    fun retry() {
        failure.value = false
        refresh(true)
    }
}
