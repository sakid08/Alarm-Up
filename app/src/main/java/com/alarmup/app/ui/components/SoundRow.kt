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
    title: String, details: String, playing: Boolean, favorite: Boolean,
    onPlay: () -> Unit, onFavorite: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPlay) {
            if (playing) Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.pause))
            else Icon(Icons.Default.PlayArrow, stringResource(R.string.play))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(details, style = MaterialTheme.typography.bodySmall)
        }
        IconToggleButton(favorite, onFavorite) {
            Icon(Icons.Default.Star, stringResource(R.string.favorite),
                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        }
    }
}
