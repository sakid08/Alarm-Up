package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AppPager(content: @Composable (AppDestination, Boolean) -> Unit) {
    val tabs = AppDestination.tabs
    val state = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        AppTabBar(state) { index -> scope.launch { state.animateScrollToPage(index, animationSpec = softSpring()) } }
        HorizontalPager(state, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) {
            content(tabs[it], state.settledPage == it)
        }
    }
}
