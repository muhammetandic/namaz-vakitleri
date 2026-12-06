package com.anttech.prayertimes.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.times.ui.TimesIntent
import com.anttech.prayertimes.features.times.ui.TimesScreen
import com.anttech.prayertimes.features.times.ui.TimesViewModel

@Composable
internal fun TimesRoute(
    navController: NavHostController,
    topBarController: TopBarController
) {
    val viewModel: TimesViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshLocationOnce()
    }
    LaunchedEffect(Unit) {
        viewModel.startTicker()
    }

    SideEffect {
        topBarController.update(
            ownerRoute = NavDestination.Times.route,
            title = state.city,
            subtitle = "Namaz Vakitleri",
            fontScale = state.fontSizeMultiplier,
            actionsKey = state.isSimpleMode
        ) {
            IconButton(
                onClick = { viewModel.sendIntent(TimesIntent.ToggleSimpleMode) },
                modifier = Modifier.testTag("toggle_simple_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FormatSize,
                    contentDescription = if (state.isSimpleMode) {
                        "Standart Moda Geç"
                    } else {
                        "Sade Moda Geç"
                    },
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = { viewModel.sendIntent(TimesIntent.UseLocation) },
                modifier = Modifier.testTag("refresh_location_button")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Mevcut Konumu Bul",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { topBarController.clear(NavDestination.Times.route) }
    }

    TimesScreen(
        state = state,
        onIntent = viewModel::sendIntent,
        wrapInScaffold = false
    )
}
