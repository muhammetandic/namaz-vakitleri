package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.settings.ui.CitySelectionScreen
import com.anttech.prayertimes.features.times.ui.TimesIntent

@Composable
internal fun CitySelectionRoute(navController: NavHostController) {
    val timesViewModel = sharedTimesViewModel(navController)
    val state by timesViewModel.uiState.collectAsStateWithLifecycle()

    CitySelectionScreen(
        currentCity = state.city,
        onCitySelected = { selectedCity ->
            timesViewModel.sendIntent(TimesIntent.ChangeCity(selectedCity))
            navController.popBackStack()
        },
        onUseLocation = {
            timesViewModel.sendIntent(TimesIntent.UseLocation)
            navController.popBackStack()
        },
        onBackClick = { navController.popBackStack() }
    )
}
