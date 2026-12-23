package com.alarmup.app.ui.screens.sounds

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.res.painterResource
import com.alarmup.app.domain.usecase.PreviewPhase
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.saveable.rememberSaveable
import com.alarmup.app.domain.usecase.SoundFilter
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.theme.*

@Composable
fun SoundsScreen() {
    if (LocalInspectionMode.current) {
        PreviewSounds()
        return
    }
    val vm: SoundsViewModel = viewModel(viewModelStoreOwner = LocalActivity.current as ComponentActivity)
    val state by vm.state.collectAsStateWithLifecycle()
    val fallback = stringResource(R.string.sound_unnamed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.import(uris.map { SoundDocument(it.toString(), fallback) })
    }
    val activity = LocalActivity.current as ComponentActivity
    DisposableEffect(activity, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !activity.isChangingConfigurations) vm.leave()
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            if (!activity.isChangingConfigurations) vm.leave()
        }
    }
    LaunchedEffect(vm) { vm.visit() }
    SoundContent(state, { picker.launch(arrayOf("audio/*", "application/ogg", "application/octet-stream")) },
        vm::cancel, vm::dismiss, vm::visit, vm::rename, vm::delete, vm::favorite, vm::filter,
        vm::toggle, vm::stopPreview)
}

@Composable
internal fun SoundContent(
    state: SoundsUiState, pick: () -> Unit, cancel: () -> Unit, dismiss: () -> Unit,
    retry: () -> Unit, rename: (Long, String) -> Unit, delete: (Long) -> Unit,
    favorite: (Long) -> Unit, filter: (SoundFilter) -> Unit,
    toggle: (Long) -> Unit = {}, stop: () -> Unit = {},
) {
    var editing by remember { mutableStateOf<Sound?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var information by rememberSaveable { mutableStateOf<Long?>(null) }
    val selection = state.filter
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Space.normal),
        verticalArrangement = Arrangement.spacedBy(Space.medium)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.sounds), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (state.running) TextButton(cancel) { Text(stringResource(R.string.cancel)) }
                else PrimaryActionButton(stringResource(R.string.sound_import), pick)
            }
        }
        item {
            OutlinedTextField(
                value = selection.query, onValueChange = { filter(selection.copy(query = it)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.sound_query)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (selection.query.isNotEmpty()) IconButton({ filter(selection.copy(query = "")) }) {
                        Icon(Icons.Default.Close, stringResource(R.string.sound_clear))
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                FilterChip(!selection.favoritesOnly, { filter(selection.copy(favoritesOnly = false)) },
                    { Text(stringResource(R.string.sound_all)) })
                FilterChip(selection.favoritesOnly, { filter(selection.copy(favoritesOnly = true)) },
                    { Text(stringResource(R.string.sound_favorites)) })
            }
        }
        if (state.running) state.progress?.let { p ->
            item {
                Text(stringResource(R.string.sound_progress, minOf(p.processed + 1, p.total), p.total, p.current.orEmpty()))
                val size = p.declaredBytes
                if (size != null && size > p.bytes) {
                    LinearProgressIndicator(progress = { p.bytes.toFloat() / size }, modifier = Modifier.fillMaxWidth())
                } else LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        state.error?.let { reason ->
            item {
                Text(stringResource(reason.message), color = MaterialTheme.colorScheme.error)
                TextButton({ dismiss(); retry() }) { Text(stringResource(R.string.retry)) }
                TextButton(dismiss) { Text(stringResource(R.string.accept)) }
            }
        }
        when {
            state.sounds == null && state.error == null -> item { Text(stringResource(R.string.loading)) }
            state.sounds?.isEmpty() == true && selection.query.isNotBlank() -> item {
                Text(stringResource(R.string.sound_no_results))
            }
            state.sounds?.isEmpty() == true && selection.favoritesOnly -> item {
                Text(stringResource(R.string.sound_no_favorites))
            }
            state.libraryEmpty -> item {
                Text(stringResource(R.string.sound_empty_list), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.sound_help), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> items(state.sounds.orEmpty(), key = { it.id }) { sound ->
                val seconds = sound.durationMs / 1000
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Box(Modifier.padding(horizontal = Space.normal, vertical = Space.small)) {
                        SoundRow(sound.name, if (sound.available) stringResource(R.string.sound_details,
                            sound.format, seconds / 60, seconds % 60) else stringResource(R.string.sound_missing),
                            { deleting = false; editing = sound }, { deleting = true; editing = sound },
                            sound.isFavorite, { favorite(sound.id) }, { information = sound.id }) {
                            val phase = state.preview?.takeIf { it.id == sound.id }?.phase
                            PreviewControls(sound.name, phase, sound.available && !state.running && !state.blocked,
                                { toggle(sound.id) }, stop)
                        }
                    }
                }
            }
        }
    }
    information?.let { id ->
        state.sounds?.find { it.id == id }?.let { SoundInformation(it) { information = null } }
    }
    editing?.let { sound ->
        SoundEditDialog(sound, deleting, { editing = null }) { name ->
            if (deleting) delete(sound.id) else rename(sound.id, name)
            editing = null
        }
    }
    if (!state.running) state.progress?.let { SoundResult(it, state.cancelled, dismiss) }
}

@AppPreviews
@Composable
private fun PreviewSounds() = PreviewLibrary(SoundsUiState(emptyList()))

@Composable
private fun PreviewControls(
    name: String, phase: PreviewPhase?, enabled: Boolean, toggle: () -> Unit, stop: () -> Unit,
) {
    if (phase != PreviewPhase.PREPARING) {
        IconButton(toggle, enabled = enabled) {
            val playing = phase == PreviewPhase.PLAYING
            val action = stringResource(if (playing) R.string.pause else R.string.play)
            val label = stringResource(R.string.sound_control, action, name)
            if (playing) Icon(painterResource(R.drawable.ic_pause), label)
            else Icon(Icons.Default.PlayArrow, label)
        }
    }
    if (phase != null) {
        IconButton(stop) {
            Icon(Icons.Default.Close, stringResource(R.string.sound_control, stringResource(R.string.stop), name))
        }
    }
}

@AppPreviews
@Composable
private fun PreviewLoading() = PreviewLibrary(SoundsUiState())

@AppPreviews
@Composable
private fun PreviewError() = PreviewLibrary(SoundsUiState(error = SoundError.DATABASE))

@AppPreviews
@Composable
private fun PreviewList() = PreviewLibrary(SoundsUiState(listOf(
    Sound(1, stringResource(R.string.preview_sound), SoundFormat.WAV.name, 12000, true)
)))

@Composable
private fun PreviewLibrary(state: SoundsUiState) {
    AlarmUpTheme { SoundContent(state, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}) }
}

@AppPreviews
@Composable
private fun PreviewNoFavorites() = PreviewLibrary(SoundsUiState(emptyList(), SoundFilter(favoritesOnly = true)))

@AppPreviews
@Composable
private fun PreviewNoMatches() = PreviewLibrary(SoundsUiState(emptyList(), SoundFilter(stringResource(R.string.preview_sound))))

@AppPreviews
@Composable
private fun PreviewInformation() {
    AlarmUpTheme {
        SoundInformation(Sound(1, stringResource(R.string.preview_sound), SoundFormat.WAV.name,
            12000, true, true, 1200000, 1700000000000)) {}
    }
}
