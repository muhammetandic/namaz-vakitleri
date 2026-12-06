package com.anttech.prayertimes.navigation

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.settings.ui.NotificationSettingsScreen
import com.anttech.prayertimes.features.settings.ui.NotificationSettingsViewModel
import com.anttech.prayertimes.features.settings.ui.rememberNotificationPermission

@Composable
internal fun NotificationSettingsRoute(navController: NavHostController) {
    val viewModel: NotificationSettingsViewModel = hiltViewModel()
    val scale = sharedFontScale(navController)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val (hasPermission, requestPermission) = rememberNotificationPermission()
    val settingsContext = LocalContext.current

    NotificationSettingsScreen(
        state = state.copy(fontSizeMultiplier = scale),
        hasNotificationPermission = hasPermission,
        onIntent = viewModel::sendIntent,
        onBackClick = { navController.popBackStack() },
        onRequestPermission = requestPermission,
        onBatteryOptimizationClick = {
            runCatching {
                settingsContext.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    )
}
