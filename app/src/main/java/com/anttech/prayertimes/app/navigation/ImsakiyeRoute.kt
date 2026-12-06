package com.anttech.prayertimes.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.anttech.prayertimes.features.calendar.ui.ImsakiyeIntent
import com.anttech.prayertimes.features.calendar.ui.ImsakiyeScreen
import com.anttech.prayertimes.features.calendar.ui.ImsakiyeViewModel

@Composable
internal fun ImsakiyeRoute(
    navController: NavHostController,
    topBarController: TopBarController
) {
    val viewModel: ImsakiyeViewModel = hiltViewModel()
    val timesViewModel = sharedTimesViewModel(navController)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scale = sharedFontScale(navController)
    val city by timesViewModel.uiState
        .map { it.city }
        .distinctUntilChanged()
        .collectAsStateWithLifecycle(initialValue = timesViewModel.uiState.value.city)

    LaunchedEffect(city) {
        val storedMonth = state.yearMonth.takeIf { it.isNotBlank() && city == state.city }
        val yearMonth = storedMonth ?: currentYearMonth()
        viewModel.sendIntent(ImsakiyeIntent.LoadImsakiye(city, yearMonth))
    }

    SideEffect {
        topBarController.update(
            ownerRoute = NavDestination.Imsakiye.route,
            title = "$city İmsakiyesi",
            subtitle = turkishMonthLabel(state.yearMonth),
            fontScale = scale,
            actionsKey = null
        ) {
            IconButton(
                onClick = { viewModel.sendIntent(ImsakiyeIntent.ShareTodayImsakiye) },
                modifier = Modifier.testTag("share_imsakiye_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Bugünün imsakiyesini paylaş",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = {
                    viewModel.sendIntent(
                        ImsakiyeIntent.LoadImsakiye(city, state.yearMonth, force = true)
                    )
                },
                modifier = Modifier.testTag("refresh_imsakiye_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "İmsakiyeyi yenile",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { topBarController.clear(NavDestination.Imsakiye.route) }
    }

    ImsakiyeScreen(
        state = state.copy(fontSizeMultiplier = scale),
        onIntent = viewModel::sendIntent,
        wrapInScaffold = false
    )
}
