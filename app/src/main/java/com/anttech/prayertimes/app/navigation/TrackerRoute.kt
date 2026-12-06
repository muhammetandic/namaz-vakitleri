package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.tracker.ui.TrackerScreen
import com.anttech.prayertimes.features.tracker.ui.TrackerViewModel

@Composable
internal fun TrackerRoute(
    navController: NavHostController,
    topBarController: TopBarController
) {
    val viewModel: TrackerViewModel = hiltViewModel()
    val scale = sharedFontScale(navController)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SideEffect {
        topBarController.update(
            ownerRoute = NavDestination.Tracker.route,
            title = "Zikirmatik",
            subtitle = "Zikir",
            fontScale = scale
        ) {}
    }
    DisposableEffect(Unit) {
        onDispose { topBarController.clear(NavDestination.Tracker.route) }
    }

    TrackerScreen(
        state = state.copy(fontSizeMultiplier = scale),
        onIntent = viewModel::sendIntent,
        wrapInScaffold = false
    )
}
