package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*

@Composable
fun SoundRow(
    title: String, details: String, onRename: () -> Unit, onDelete: () -> Unit,
    favorite: Boolean, onFavorite: () -> Unit, onInfo: () -> Unit,
    controls: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (controls != null) controls()
        else Icon(painterResource(R.drawable.ic_graphiceq), null, Modifier.padding(end = Space.medium))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(details, style = MaterialTheme.typography.bodySmall)
        }
        IconToggleButton(checked = favorite, onCheckedChange = { onFavorite() }) {
            Icon(Icons.Default.Star, stringResource(R.string.sound_favorite_action,
                stringResource(R.string.favorite), title),
                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        }
        Box {
            var expanded by remember { mutableStateOf(false) }
            IconButton(onClick = { expanded = true }) {
                Icon(Icons.Default.MoreVert, stringResource(R.string.sound_actions, title))
            }
            DropdownMenu(expanded, { expanded = false }) {
                DropdownMenuItem({ Text(stringResource(R.string.sound_info)) }, { expanded = false; onInfo() })
                DropdownMenuItem({ Text(stringResource(R.string.sound_rename)) }, { expanded = false; onRename() })
                DropdownMenuItem({ Text(stringResource(R.string.sound_delete)) }, { expanded = false; onDelete() })
            }
        }
    }
}
