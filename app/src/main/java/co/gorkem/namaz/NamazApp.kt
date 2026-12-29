package co.gorkem.namaz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import co.gorkem.namaz.R
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.ui.navigation.AppRoute
import co.gorkem.namaz.ui.navigation.BottomSheetSceneStrategy
import co.gorkem.namaz.ui.navigation.Navigator
import co.gorkem.namaz.ui.navigation.rememberNavigationState
import co.gorkem.namaz.ui.navigation.toEntries
import co.gorkem.namaz.ui.screens.calendar.CalendarScreen
import co.gorkem.namaz.ui.screens.cityselection.CitySelectionScreen
import co.gorkem.namaz.ui.screens.home.HomeScreen
import co.gorkem.namaz.ui.screens.onboarding.OnboardingScreen
import co.gorkem.namaz.ui.screens.qada.KazaScreen
import co.gorkem.namaz.ui.screens.qibla.QiblaScreen
import co.gorkem.namaz.ui.screens.settings.SettingsScreen
import co.gorkem.namaz.ui.screens.zikirmatik.ZikirmatikScreen
import co.gorkem.namaz.ui.theme.AppThemeSelection
import co.gorkem.namaz.ui.theme.LocalPrayerContext
import co.gorkem.namaz.ui.theme.NamazMotion
import co.gorkem.namaz.ui.theme.NamazTheme
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppThemeEntryPoint {
    fun userPreferencesRepository(): UserPreferencesRepository
}

@Composable
fun rememberAppTheme(): AppThemeSelection {
    val context = LocalContext.current
    val entryPoint = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, AppThemeEntryPoint::class.java)
    }
    val repo = remember { entryPoint.userPreferencesRepository() }
    val prefs by repo.preferences.collectAsState(initial = null)
    val initialOrdinal = remember {
        context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
            .getInt("theme_id", 0)
    }
    val ordinal = prefs?.appTheme ?: initialOrdinal
    return AppThemeSelection.values().getOrElse(ordinal) { AppThemeSelection.EMERALD_OASIS }
}

sealed class BottomNavItem(
    val route: AppRoute,
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Times : BottomNavItem(
        route = AppRoute.Times,
        titleRes = R.string.nav_times,
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Rounded.Schedule
    )
    data object Qibla : BottomNavItem(
        route = AppRoute.Qibla,
        titleRes = R.string.nav_qibla,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Rounded.Explore
    )
    data object Zikirmatik : BottomNavItem(
        route = AppRoute.Zikirmatik,
        titleRes = R.string.nav_zikirmatik,
        selectedIcon = Icons.Filled.FilterVintage,
        unselectedIcon = Icons.Rounded.FilterVintage
    )
    data object Qada : BottomNavItem(
        route = AppRoute.Qada,
        titleRes = R.string.nav_qada,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Rounded.CheckCircle
    )
}

@Composable
fun rememberOnboardingCompleted(): Boolean {
    val context = LocalContext.current
    val entryPoint = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, AppThemeEntryPoint::class.java)
    }
    val repo = remember { entryPoint.userPreferencesRepository() }
    val prefs by repo.preferences.collectAsState(initial = null)
    val initialCompleted = remember {
        context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("onboarding_completed", false)
    }
    return prefs?.onboardingCompleted ?: initialCompleted
}

private val allAppRoutes: List<AppRoute> = listOf(
    AppRoute.Times,
    AppRoute.Zikirmatik,
    AppRoute.Qada,
    AppRoute.Qibla,
    AppRoute.Calendar,
    AppRoute.Settings,
    AppRoute.CitySelection
)

private val topLevelOrder: List<AppRoute> = listOf(
    AppRoute.Times,
    AppRoute.Zikirmatik,
    AppRoute.Qada,
    AppRoute.Qibla
)

private val topLevelRouteSet: Set<NavKey> = topLevelOrder.toSet()

/**
 * Resolves the underlying [AppRoute] from a Navigation 3 [Scene].
 * SinglePaneScene uses `entry.contentKey` (a String by default) as `scene.key`,
 * so direct `scene.key as? AppRoute` always returned null previously.
 */
private fun Scene<NavKey>.resolveAppRoute(): AppRoute? {
    val direct = key as? AppRoute
    if (direct != null) return direct
    val keyString = key.toString()
    return allAppRoutes.firstOrNull { it.toString() == keyString }
}

private fun topLevelTabTransition(
    initialKey: AppRoute,
    targetKey: AppRoute
): ContentTransform {
    val initialIdx = topLevelOrder.indexOf(initialKey)
    val targetIdx = topLevelOrder.indexOf(targetKey)
    val dir = if (targetIdx >= initialIdx) 1 else -1
    return (slideInHorizontally(
        animationSpec = tween(220, easing = NamazMotion.EmphasizedDecelerate),
        initialOffsetX = { fullWidth -> (fullWidth * 0.05f).toInt() * dir }
    ) + fadeIn(tween(200, easing = NamazMotion.EmphasizedDecelerate))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(150, easing = NamazMotion.EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.04f).toInt() * dir }
        ) + fadeOut(tween(130, easing = NamazMotion.EmphasizedAccelerate)))
}

private fun AnimatedContentTransitionScope<Scene<NavKey>>.forwardNavTransition(): ContentTransform {
    val initialKey = initialState.resolveAppRoute()
    val targetKey = targetState.resolveAppRoute()
    if (initialKey != null && targetKey != null && initialKey in topLevelRouteSet && targetKey in topLevelRouteSet) {
        return topLevelTabTransition(initialKey, targetKey)
    }
    return (slideInHorizontally(
        animationSpec = tween(300, easing = NamazMotion.EmphasizedDecelerate),
        initialOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() }
    ) + fadeIn(tween(240, easing = NamazMotion.EmphasizedDecelerate))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(240, easing = NamazMotion.EmphasizedDecelerate),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() }
        ) + fadeOut(tween(180, easing = NamazMotion.EmphasizedAccelerate)))
}

private fun AnimatedContentTransitionScope<Scene<NavKey>>.popNavTransition(
    swipeEdge: Int? = null
): ContentTransform {
    val initialKey = initialState.resolveAppRoute()
    val targetKey = targetState.resolveAppRoute()
    if (initialKey != null && targetKey != null && initialKey in topLevelRouteSet && targetKey in topLevelRouteSet) {
        return topLevelTabTransition(initialKey, targetKey)
    }
    val exitSign = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
    return (slideInHorizontally(
        animationSpec = tween(280, easing = NamazMotion.EmphasizedDecelerate),
        initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() * exitSign }
    ) + fadeIn(tween(220, easing = NamazMotion.EmphasizedDecelerate))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(240, easing = NamazMotion.EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (fullWidth * 0.24f).toInt() * exitSign }
        ) + fadeOut(tween(180, easing = NamazMotion.EmphasizedAccelerate)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamazApp() {
    val navigationState = rememberNavigationState(
        startRoute = AppRoute.Times,
        topLevelRoutes = topLevelRouteSet
    )

    val navigator = remember { Navigator(navigationState) }
    val bottomSheetStrategy = remember { BottomSheetSceneStrategy<NavKey>() }
    val currentTheme = rememberAppTheme()
    val onboardingCompleted = rememberOnboardingCompleted()
    var showOnboardingCitySheet by remember { mutableStateOf(false) }
    var currentPrayerContext by remember { mutableStateOf<PrayerName?>(null) }
    var bottomBarHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current

    val items = remember {
        listOf(
            BottomNavItem.Times,
            BottomNavItem.Zikirmatik,
            BottomNavItem.Qada,
            BottomNavItem.Qibla
        )
    }

    val entryProvider = entryProvider<NavKey> {
        entry<AppRoute.Times> {
            HomeScreen(
                modifier = Modifier.padding(bottom = bottomBarHeight),
                onLocationClick = { navigator.navigate(AppRoute.CitySelection) },
                onNavigateToTesbihat = { navigator.navigate(AppRoute.Zikirmatik) },
                onNavigateToCalendar = { navigator.navigate(AppRoute.Calendar) },
                onNavigateToSettings = { navigator.navigate(AppRoute.Settings) },
                onPrayerContextChanged = { currentPrayerContext = it }
            )
        }
        entry<AppRoute.Qibla> {
            QiblaScreen(
                modifier = Modifier.padding(bottom = bottomBarHeight),
                onSetLocationClick = { navigator.navigate(AppRoute.CitySelection) }
            )
        }
        entry<AppRoute.Zikirmatik> {
            ZikirmatikScreen(
                modifier = Modifier.padding(bottom = bottomBarHeight)
            )
        }
        entry<AppRoute.Qada> {
            KazaScreen(
                modifier = Modifier.padding(bottom = bottomBarHeight)
            )
        }
        entry<AppRoute.Calendar> {
            CalendarScreen(onBack = { navigator.goBack() })
        }
        entry<AppRoute.Settings> {
            SettingsScreen(
                onLocationClick = { navigator.navigate(AppRoute.CitySelection) },
                onBack = { navigator.goBack() }
            )
        }
        entry<AppRoute.CitySelection>(
            metadata = BottomSheetSceneStrategy.bottomSheet()
        ) {
            CitySelectionScreen(
                onCitySelected = { navigator.goBack() },
                onBack = { navigator.goBack() }
            )
        }
    }

    val currentStack = navigationState.backStacks[navigationState.topLevelRoute]
    val effectiveBaseRoute = currentStack?.lastOrNull { it != AppRoute.CitySelection }
    val showBottomBar = effectiveBaseRoute == null || effectiveBaseRoute in topLevelRouteSet

    CompositionLocalProvider(LocalPrayerContext provides currentPrayerContext) {
    NamazTheme(currentTheme = currentTheme) {
        AnimatedContent(
            targetState = onboardingCompleted,
            transitionSpec = {
                (fadeIn(tween(380, easing = NamazMotion.EmphasizedDecelerate)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(380, easing = NamazMotion.EmphasizedDecelerate))) togetherWith
                    (fadeOut(tween(200, easing = NamazMotion.EmphasizedAccelerate)) +
                        scaleOut(targetScale = 1.02f, animationSpec = tween(220, easing = NamazMotion.EmphasizedAccelerate)))
            },
            label = "onboarding_root_transition"
        ) { isCompleted ->
            if (!isCompleted) {
                OnboardingScreen(
                    onFinished = { showOnboardingCitySheet = false },
                    onOpenCitySelection = { showOnboardingCitySheet = true }
                )

                if (showOnboardingCitySheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showOnboardingCitySheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        CitySelectionScreen(
                            onCitySelected = { showOnboardingCitySheet = false },
                            onBack = { showOnboardingCitySheet = false }
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavDisplay(
                        entries = navigationState.toEntries(entryProvider),
                        modifier = Modifier.fillMaxSize(),
                        onBack = { navigator.goBack() },
                        sceneStrategy = remember { bottomSheetStrategy.then(SinglePaneSceneStrategy()) },
                        transitionSpec = { forwardNavTransition() },
                        popTransitionSpec = { popNavTransition() },
                        predictivePopTransitionSpec = { swipeEdge -> popNavTransition(swipeEdge) }
                    )

                    AnimatedVisibility(
                        visible = showBottomBar,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(
                            animationSpec = tween(260, easing = NamazMotion.EmphasizedDecelerate),
                            initialOffsetY = { it }
                        ) + fadeIn(tween(200, easing = NamazMotion.EmphasizedDecelerate)),
                        exit = slideOutVertically(
                            animationSpec = tween(190, easing = NamazMotion.EmphasizedAccelerate),
                            targetOffsetY = { it }
                        ) + fadeOut(tween(140, easing = NamazMotion.EmphasizedAccelerate))
                    ) {
                        NavigationBar(
                            modifier = Modifier.onSizeChanged { size ->
                                if (size.height > 0) {
                                    bottomBarHeight = with(density) { size.height.toDp() }
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp
                        ) {
                            items.forEach { item ->
                                val selected = navigationState.topLevelRoute == item.route
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.titleRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.titleRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    selected = selected,
                                    onClick = { navigator.navigate(item.route) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
