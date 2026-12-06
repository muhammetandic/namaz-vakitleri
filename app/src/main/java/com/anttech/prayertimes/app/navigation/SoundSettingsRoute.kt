package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.settings.ui.SoundSettingsScreen
import com.anttech.prayertimes.features.settings.ui.SoundSettingsViewModel

@Composable
internal fun SoundSettingsRoute(navController: NavHostController) {
    val viewModel: SoundSettingsViewModel = hiltViewModel()
    val scale = sharedFontScale(navController)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SoundSettingsScreen(
        state = state.copy(fontSizeMultiplier = scale),
        onIntent = viewModel::sendIntent,
        onBackClick = { navController.popBackStack() }
    )
}
