package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.*

enum class ScreenState { Loading, Empty, Error }

@Composable
fun EmptyState(page: AppDestination, state: ScreenState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.large),
        verticalArrangement = Arrangement.spacedBy(Space.normal, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.primaryContainer) {
            Box(Modifier.size(Size.illustration), contentAlignment = Alignment.Center) {
                Icon(painterResource(page.icon), null, Modifier.size(Size.touch))
            }
        }
        Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium)
        when (state) {
            ScreenState.Loading -> Text(stringResource(R.string.loading))
            ScreenState.Error -> Text(stringResource(R.string.error), color = colors.error)
            ScreenState.Empty -> Surface(shape = Size.pill, color = colors.secondaryContainer) {
                Text(stringResource(R.string.pending, page.phase),
                    Modifier.padding(horizontal = Space.normal, vertical = Space.small),
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ScreenPreview(content: @Composable (ScreenState) -> Unit) {
    AlarmUpTheme {
        Surface {
            Column {
                ScreenState.entries.forEach { state ->
                    Box(Modifier.height(Size.sheet / 2)) { content(state) }
                }
            }
        }
    }
}
