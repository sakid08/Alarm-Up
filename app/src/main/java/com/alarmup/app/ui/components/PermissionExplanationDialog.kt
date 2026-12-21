package com.alarmup.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.model.PermissionAction.*

@Composable
fun PermissionExplanationDialog(
    prompt: PermissionPrompt, launch: () -> Unit, proceed: () -> Unit, cancel: () -> Unit,
) {
    AlertDialog(onDismissRequest = cancel, title = { Text(stringResource(R.string.permissions)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (prompt.limited) Text(stringResource(R.string.access_limited))
                if (prompt.missingExact || prompt.action == EXACT) Text(stringResource(R.string.exact_explain))
                if (prompt.missingFull || prompt.action == FULL) Text(stringResource(R.string.access_full_help))
                val message = when (prompt.action) {
                    REQUEST_NOTICE, NOTICE_SETTINGS -> R.string.notice_explain
                    CHANNEL -> R.string.access_channel
                    APP -> R.string.battery_help
                    SOUND -> R.string.access_volume
                    else -> null
                }
                if (message != null) Text(stringResource(message))
                if (prompt.contextual && prompt.action != null) Text(stringResource(R.string.access_return))
            }
        },
        confirmButton = {
            if (prompt.action != null) TextButton(onClick = launch) {
                Text(stringResource(if (prompt.action == REQUEST_NOTICE) R.string.access_request else R.string.access_settings))
            } else TextButton(onClick = proceed) { Text(stringResource(R.string.access_continue)) }
        },
        dismissButton = {
            Column {
                if (prompt.contextual && prompt.action != null) TextButton(onClick = proceed) {
                    Text(stringResource(R.string.access_continue))
                }
                TextButton(onClick = cancel) { Text(stringResource(R.string.cancel)) }
            }
        })
}
