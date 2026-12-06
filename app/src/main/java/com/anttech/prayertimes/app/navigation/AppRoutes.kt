package com.anttech.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.anttech.prayertimes.features.qibla.ui.QiblaIntent
import com.anttech.prayertimes.features.times.ui.TimesViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun sharedTimesViewModel(navController: NavHostController): TimesViewModel {
    return hiltViewModel(navController.getBackStackEntry(NavDestination.Times.route))
}

@Composable
internal fun sharedFontScale(navController: NavHostController): Float {
    val timesViewModel = sharedTimesViewModel(navController)
    val scale by timesViewModel.uiState
        .map { it.fontSizeMultiplier }
        .distinctUntilChanged()
        .collectAsStateWithLifecycle(initialValue = timesViewModel.uiState.value.fontSizeMultiplier)
    return scale
}

@Composable
internal fun DefaultAppRoute(
    route: String,
    navController: NavHostController,
    topBarController: TopBarController
) {
    when (route) {
        NavDestination.Times.route -> TimesRoute(navController, topBarController)
        NavDestination.Imsakiye.route -> ImsakiyeRoute(navController, topBarController)
        NavDestination.Qibla.route -> QiblaRoute(navController, topBarController)
        NavDestination.Tracker.route -> TrackerRoute(navController, topBarController)
        NavDestination.Sounds.route -> SoundSettingsRoute(navController)
        AppRoute.SETTINGS -> SettingsRoute(navController)
        AppRoute.NOTIFICATIONS_SETTINGS -> NotificationSettingsRoute(navController)
        AppRoute.PERMISSIONS -> PermissionsRoute(navController)
        AppRoute.CITY_SELECTION -> CitySelectionRoute(navController)
        AppRoute.ABOUT -> com.anttech.prayertimes.features.settings.ui.AboutScreen(
            onBackClick = { navController.popBackStack() }
        )
    }
}

@Composable
internal fun CompassLifecycle(
    latitude: Double,
    longitude: Double,
    cityName: String,
    onIntent: (QiblaIntent) -> Unit
) {
    LaunchedEffect(latitude, longitude, cityName) {
        onIntent(
            QiblaIntent.StartCompass(
                latitude = latitude,
                longitude = longitude,
                cityName = cityName
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onIntent(QiblaIntent.StopCompass) }
    }
}

internal fun currentYearMonth(): String {
    return DateTimeFormatter.ofPattern("yyyy-MM").format(LocalDate.now())
}

internal fun turkishMonthLabel(yearMonth: String): String {
    if (yearMonth.isBlank()) return "Aylık İmsakiye"
    return runCatching {
        YearMonth.parse(yearMonth)
            .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr-TR")))
            .replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr-TR")) }
    }.getOrElse { yearMonth }
}
