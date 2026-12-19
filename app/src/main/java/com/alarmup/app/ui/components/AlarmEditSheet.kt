package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditSheet(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    basic: @Composable ColumnScope.() -> Unit,
    advanced: (@Composable () -> Unit)? = null,
) {
    val state = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = {
        onDismiss()
        // If the editor stays mounted for discard confirmation, restore the sheet.
        scope.launch { if (!state.isVisible) state.show() }
    }, sheetState = state, sheetMaxWidth = Size.sheet) {
        AlarmEditContent(onDismiss, onSave, basic, advanced)
    }
}

@Composable
internal fun AlarmEditContent(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    basic: @Composable ColumnScope.() -> Unit,
    advanced: (@Composable () -> Unit)? = null,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(Space.large),
        verticalArrangement = Arrangement.spacedBy(Space.normal)) {
        basic()
        if (advanced != null) ExpandableSection(stringResource(R.string.advanced), advanced)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            PrimaryActionButton(stringResource(R.string.save), onSave)
        }
    }
}
