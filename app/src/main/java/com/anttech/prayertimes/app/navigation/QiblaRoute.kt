package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.qibla.ui.QiblaIntent
import com.anttech.prayertimes.features.qibla.ui.QiblaScreen
import com.anttech.prayertimes.features.qibla.ui.QiblaViewModel

@Composable
internal fun QiblaRoute(
    navController: NavHostController,
    topBarController: TopBarController
) {
    val viewModel: QiblaViewModel = hiltViewModel()
    val timesViewModel = sharedTimesViewModel(navController)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val timesState by timesViewModel.uiState.collectAsStateWithLifecycle()

    CompassLifecycle(
        latitude = timesState.latitude,
        longitude = timesState.longitude,
        cityName = timesState.city,
        onIntent = viewModel::sendIntent
    )

    SideEffect {
        topBarController.update(
            ownerRoute = NavDestination.Qibla.route,
            title = "Kıble Pusulası",
            subtitle = "Kıble Yönü",
            fontScale = timesState.fontSizeMultiplier
        ) {}
    }
    DisposableEffect(Unit) {
        onDispose { topBarController.clear(NavDestination.Qibla.route) }
    }

    QiblaScreen(
        state = state,
        onIntent = viewModel::sendIntent,
        fontScale = timesState.fontSizeMultiplier,
        wrapInScaffold = false
    )
}
