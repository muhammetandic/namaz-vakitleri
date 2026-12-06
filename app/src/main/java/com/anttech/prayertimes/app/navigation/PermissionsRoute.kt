package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.settings.ui.PermissionsRoute

@Composable
internal fun PermissionsRoute(navController: NavHostController) {
    PermissionsRoute(
        onBackClick = { navController.popBackStack() },
        fontSizeMultiplier = sharedFontScale(navController)
    )
}
