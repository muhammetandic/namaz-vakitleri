package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.times.ui.TimesIntent
import com.anttech.prayertimes.features.settings.ui.SettingsScreen

@Composable
internal fun SettingsRoute(navController: NavHostController) {
    val timesViewModel = sharedTimesViewModel(navController)
    val state by timesViewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        isSimpleMode = state.isSimpleMode,
        fontScale = state.fontSizeMultiplier,
        onSimpleModeToggle = {
            timesViewModel.sendIntent(TimesIntent.ToggleSimpleMode)
        },
        onFontScaleChange = { scale ->
            timesViewModel.sendIntent(TimesIntent.SetFontScale(scale))
        },
        onBackClick = { navController.popBackStack() },
        onSoundSettingsClick = { navController.navigate(NavDestination.Sounds.route) },
        onNotificationsClick = { navController.navigate(AppRoute.NOTIFICATIONS_SETTINGS) },
        onCitySelectionClick = { navController.navigate(AppRoute.CITY_SELECTION) },
        onAboutClick = { navController.navigate(AppRoute.ABOUT) },
        onPermissionsClick = { navController.navigate(AppRoute.PERMISSIONS) }
    )
}
