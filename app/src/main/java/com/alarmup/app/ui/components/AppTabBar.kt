package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.lerp
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.*

@Composable
fun AppTabBar(state: PagerState, onSelect: (Int) -> Unit) {
    val current = state.currentPage
    PrimaryScrollableTabRow(
        selectedTabIndex = current,
        edgePadding = Space.normal,
        indicator = {
            Box(Modifier.tabIndicatorLayout { measurable, constraints, positions ->
                val page = state.currentPage
                val offset = state.currentPageOffsetFraction
                val next = (page + offset.compareTo(0f)).coerceIn(positions.indices)
                val start = positions[page]
                val end = positions[next]
                val fraction = kotlin.math.abs(offset)
                val x = lerp(start.left, end.left, fraction).roundToPx()
                val width = lerp(start.width, end.width, fraction).roundToPx()
                val bar = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(bar.width, bar.height) { bar.placeRelative(x, 0) }
            }.height(Space.tiny).background(MaterialTheme.colorScheme.primary, Size.pill))
        },
    ) {
        AppDestination.tabs.forEachIndexed { index, page ->
            Tab(selected = current == index, onClick = { onSelect(index) }) {
                Column(Modifier.padding(horizontal = Space.normal, vertical = Space.medium),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.tiny)) {
                    Icon(painterResource(page.icon), null)
                    Text(stringResource(page.title), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
