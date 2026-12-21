package com.alarmup.app.ui.screens.permissions

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.model.PermissionAction.*
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.theme.*

@Composable
fun PermissionsScreen() {
    val vm: PermissionsViewModel = viewModel(viewModelStoreOwner = LocalActivity.current as ComponentActivity)
    val report by vm.report.collectAsStateWithLifecycle()
    val running by vm.running.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    PermissionContent(report, running, error, vm::retry, vm::voluntary)
}

@Composable
private fun PermissionContent(
    report: PermissionReport?, running: Boolean, error: Boolean, retry: () -> Unit,
    request: (PermissionAction) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.normal),
        verticalArrangement = Arrangement.spacedBy(Space.medium)) {
        Text(stringResource(R.string.permissions), style = MaterialTheme.typography.titleLarge)
        if (error) {
            StatusBanner(stringResource(R.string.access_error))
            OutlinedButton(onClick = retry) { Text(stringResource(R.string.retry)) }
        }
        if (report == null) {
            if (!error) Text(stringResource(R.string.loading))
            return@Column
        }
        val facts = report.facts
        if (report.limited) StatusBanner(stringResource(R.string.access_limited))
        PermissionStatusRow(R.string.access_exact, report.exact, request)
        PermissionStatusRow(R.string.access_notice, report.notice, request)
        PermissionStatusRow(R.string.access_full, report.full, request)
        Text(stringResource(R.string.access_service), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (facts.declared) R.string.service_declared else R.string.service_missing))
        Text(stringResource(if (facts.serviceAvailable) R.string.service_available else R.string.service_unavailable))
        Text(stringResource(if (running) R.string.service_running else R.string.service_idle))
        Text(stringResource(R.string.access_battery), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(when (facts.restricted) {
            true -> R.string.battery_restricted
            false -> R.string.battery_free
            null -> R.string.battery_unknown
        }))
        Text(stringResource(R.string.battery_help))
        OutlinedButton(onClick = { request(APP) }) { Text(stringResource(R.string.access_settings)) }
        Text(stringResource(R.string.access_volume), style = MaterialTheme.typography.titleMedium)
        if (facts.muted) StatusBanner(stringResource(R.string.muted_alarm))
        else Text(stringResource(R.string.access_volume_on))
        OutlinedButton(onClick = { request(SOUND) }) { Text(stringResource(R.string.access_settings)) }
    }
}

@Composable
private fun PermissionStatusRow(title: Int, status: PermissionStatus, request: (PermissionAction) -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(Space.normal), verticalArrangement = Arrangement.spacedBy(Space.small)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.medium)) {
                Icon(painterResource(R.drawable.ic_lock), null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(when (status.state) {
                PermissionState.GRANTED -> R.string.access_granted
                PermissionState.DENIED -> R.string.access_denied
                PermissionState.MANUAL -> R.string.access_manual
                PermissionState.UNAVAILABLE -> R.string.access_unavailable
            }))
            status.action?.let { action ->
                if (action == CHANNEL) Text(stringResource(R.string.access_channel))
                if (action == REQUEST_NOTICE) {
                    Button(onClick = { request(action) }) { Text(stringResource(R.string.access_request)) }
                    Text(stringResource(R.string.access_notice_help))
                }
                OutlinedButton(onClick = { request(if (action == REQUEST_NOTICE) NOTICE_SETTINGS else action) }) {
                    Text(stringResource(R.string.access_settings))
                }
            }
        }
    }
}

@AppPreviews
@Composable
private fun PreviewPermissions() {
    ScreenPreview { state ->
        val data = if (state == ScreenState.Empty) PermissionReport(
            PermissionFacts(34, Access(true, false, false), false, false, true, true, true, true),
            PermissionStatus(PermissionState.GRANTED), PermissionStatus(PermissionState.DENIED, REQUEST_NOTICE),
            PermissionStatus(PermissionState.MANUAL, FULL)) else null
        PermissionContent(data, false, state == ScreenState.Error, {}, {})
    }
}
