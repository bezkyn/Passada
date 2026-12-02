/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package de.tadris.fitness.ui.navigation

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import de.tadris.fitness.Instance
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.ui.ImportHandler
import de.tadris.fitness.ui.ImportViewModel
import de.tadris.fitness.ui.dashboard.DashboardScreen
import de.tadris.fitness.ui.settings.AboutScreen
import de.tadris.fitness.ui.settings.BackupSettingsScreen
import de.tadris.fitness.ui.settings.ConfigureExportTargetsScreen
import de.tadris.fitness.ui.settings.InterfaceSettingsScreen
import de.tadris.fitness.ui.settings.ProfileSettingsScreen
import de.tadris.fitness.ui.record.RecordingRoute
import de.tadris.fitness.ui.settings.RecordingSettingsScreen
import de.tadris.fitness.ui.settings.SettingsScreen
import de.tadris.fitness.ui.settings.VoiceAnnouncementsSettingsScreen
import de.tadris.fitness.ui.settings.debug.DebugSettingsScreen
import de.tadris.fitness.ui.settings.interval.EditIntervalSetScreen
import de.tadris.fitness.ui.settings.interval.ManageIntervalSetsScreen
import de.tadris.fitness.ui.settings.workout_type.EditWorkoutTypeScreen
import de.tadris.fitness.ui.settings.workout_type.ManageWorkoutTypesScreen
import de.tadris.fitness.ui.statistics.StatisticsScreen
import de.tadris.fitness.ui.steps.ActiveMinuteStatsScreen
import de.tadris.fitness.ui.steps.StepsSettingsScreen
import de.tadris.fitness.ui.workout.ShareWorkoutScreen
import de.tadris.fitness.ui.workout.enter.EnterWorkoutScreen
import de.tadris.fitness.ui.workout.show.DiagramType
import de.tadris.fitness.ui.workout.show.EditWorkoutStartEndScreen
import de.tadris.fitness.ui.workout.show.ShowWorkoutFullscreenMapScreen
import de.tadris.fitness.ui.workout.show.ShowWorkoutMapDiagramScreen
import de.tadris.fitness.ui.workout.show.ShowWorkoutScreen
import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Dashboard : Route

    @Serializable
    data class ShowWorkout(val id: Long) : Route

    @Serializable
    data class ShowWorkoutFullscreenMap(val id: Long) : Route

    @Serializable
    data class ShowWorkoutMapDiagram(val id: Long, val diagramType: DiagramType) : Route

    @Serializable
    data class EditWorkoutStartEnd(val id: Long) : Route

    /** id == 0L means create new workout, non-zero means edit existing */
    @Serializable
    data class EnterWorkout(val id: Long = 0L) : Route

    @Serializable
    data class ShareWorkout(val id: Long) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object ProfileSettings : Route

    @Serializable
    data object InterfaceSettings : Route

    @Serializable
    data object RecordingSettings : Route

    @Serializable
    data object VoiceAnnouncementsSettings : Route

    @Serializable
    data object BackupSettings : Route

    @Serializable
    data class ConfigureExportTargets(val sourceId: String) : Route

    @Serializable
    data object About : Route

    @Serializable
    data object ManageIntervalSets : Route

    @Serializable
    data class EditIntervalSet(val setId: Long) : Route

    @Serializable
    data object DebugSettings : Route

    @Serializable
    data object ManageWorkoutTypes : Route

    /** typeId == "" means create new workout type */
    @Serializable
    data class EditWorkoutType(val typeId: String = "") : Route

    /**
     * Recording screen. The UI variant is chosen by the workout type.
     */
    @Serializable
    data class Recording(val workoutTypeId: String? = null, val isLaunchAction: Boolean = false) : Route

    @Serializable
    data object ActiveMinuteStats : Route

    @Serializable
    data object StepsOverview : Route

    @Serializable
    data object WorkoutStatistics : Route

    /** Passada: lista completa de atividades (aba Histórico). */
    @Serializable
    data object History : Route

    /** Passada: tema e unidades. */
    @Serializable
    data object Appearance : Route

    @Serializable
    data object Onboarding : Route

    /** Restaurar backup a partir da abertura: ao terminar, volta para a abertura. */
    @Serializable
    data object OnboardingRestore : Route

    @Serializable
    data object Achievements : Route

    @Serializable
    data object Shoes : Route

    @Serializable
    data object Guided : Route

    @Serializable
    data object FavoriteRoutes : Route

    @Serializable
    data object HealthConnect : Route

    @Serializable
    data object YearReview : Route

    @Serializable
    data object Reminders : Route
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    onRecord: () -> Unit,
    onRecordLast: (WorkoutType) -> Unit,
) {
    val context = LocalContext.current
    val importVm: ImportViewModel = viewModel()

    ImportHandler(vm = importVm)

    var showNewActivity by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val lastWorkoutType = androidx.compose.runtime.remember { mutableLastType(context) }
    if (showNewActivity) {
        de.tadris.fitness.ui.dashboard.NewActivitySheet(
            lastWorkoutType = lastWorkoutType,
            onDismiss = { showNewActivity = false },
            onRecord = { showNewActivity = false; onRecord() },
            onRecordLast = { t -> showNewActivity = false; onRecordLast(t) },
            onEnterWorkout = { showNewActivity = false; navController.navigate(Route.EnterWorkout()) },
            onImport = { showNewActivity = false; importVm.requestImport() },
        )
    }
    val openTab: (de.tadris.fitness.ui.dashboard.PassadaTab) -> Unit = { tab ->
        val route: Route = when (tab) {
            de.tadris.fitness.ui.dashboard.PassadaTab.HOME -> Route.Dashboard
            de.tadris.fitness.ui.dashboard.PassadaTab.STATS -> Route.WorkoutStatistics
            de.tadris.fitness.ui.dashboard.PassadaTab.HISTORY -> Route.History
            de.tadris.fitness.ui.dashboard.PassadaTab.PROFILE -> Route.Settings
        }
        if (route == Route.Dashboard) navController.popBackStack(Route.Dashboard, false)
        else navController.navigate(route) { popUpTo(Route.Dashboard); launchSingleTop = true }
    }

    val glassUi = de.tadris.fitness.ui.theme.PassadaTheme.colors.glass
    NavHost(
        navController = navController,
        startDestination = if (Instance.getInstance(context).userPreferences.onboardingDone) Route.Dashboard else Route.Onboarding,
        // No Vidro as telas são transparentes sobre o mesmo fundo: esmaecer em vez de deslizar
        enterTransition = { if (glassUi) fadeIn() else slideInHorizontally { it } },
        exitTransition = { if (glassUi) fadeOut() else slideOutHorizontally { -it } },
        popEnterTransition = { if (glassUi) fadeIn() else slideInHorizontally { -it } },
        popExitTransition = { if (glassUi) fadeOut() else slideOutHorizontally { it } },
    ) {
        composable<Route.Dashboard> {
            DashboardScreen(
                onWorkoutClick = { workout ->
                    navController.navigate(Route.ShowWorkout(workout.id))
                },
                onDeleteWorkout = { workout ->
                    Thread {
                        Instance.getInstance(context).db.workoutDao().deleteWorkout(workout)
                        de.tadris.fitness.health.HealthSync.onWorkoutDeleted(context, workout)
                    }.start()
                },
                onRecord = onRecord,
                onRecordLast = onRecordLast,
                onEnterWorkout = { navController.navigate(Route.EnterWorkout()) },
                onImport = { importVm.requestImport() },
                onSettings = { navController.navigate(Route.Settings) },
                onStatistics = { navController.navigate(Route.WorkoutStatistics) },
                onStepDetails = { navController.navigate(Route.StepsOverview) },
                onActiveMinuteStats = { navController.navigate(Route.ActiveMinuteStats) },
                onHistory = { openTab(de.tadris.fitness.ui.dashboard.PassadaTab.HISTORY) },
                onReminders = { navController.navigate(Route.Reminders) },
                onAchievements = { navController.navigate(Route.Achievements) },
                onShoes = { navController.navigate(Route.Shoes) },
            )
        }
        composable<Route.Onboarding> { entry ->
            val restored by entry.savedStateHandle.getStateFlow("restored", false).collectAsState()
            de.tadris.fitness.ui.onboarding.OnboardingScreen(
                restored = restored,
                onRestoredHandled = { entry.savedStateHandle["restored"] = false },
                onFinish = { record, typeId ->
                    navController.navigate(Route.Dashboard) { popUpTo(navController.graph.id) { inclusive = true } }
                    if (record) {
                        val type = typeId.takeIf { it.isNotEmpty() }?.let {
                            runCatching { de.tadris.fitness.data.WorkoutTypeManager.getInstance().getWorkoutTypeById(context, it) }.getOrNull()
                        }
                        if (type != null) onRecordLast(type) else onRecord()
                    }
                },
                onRestoreBackup = { navController.navigate(Route.OnboardingRestore) },
            )
        }
        composable<Route.OnboardingRestore> {
            BackupSettingsScreen(
                onBack = { navController.popBackStack() },
                onRestored = {
                    navController.previousBackStackEntry?.savedStateHandle?.set("restored", true)
                    navController.popBackStack()
                },
            )
        }
        composable<Route.Guided> {
            de.tadris.fitness.ui.guided.GuidedWorkoutsScreen(
                onBack = { navController.popBackStack() },
                onManage = { navController.navigate(Route.ManageIntervalSets) },
            )
        }
        composable<Route.FavoriteRoutes> {
            de.tadris.fitness.ui.routes.FavoriteRoutesScreen(
                onBack = { navController.popBackStack() },
                onOpenWorkout = { id -> navController.navigate(Route.ShowWorkout(id)) },
            )
        }
        composable<Route.HealthConnect> {
            de.tadris.fitness.ui.health.HealthConnectScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Shoes> {
            de.tadris.fitness.ui.gear.ShoesScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Achievements> {
            de.tadris.fitness.ui.motivation.AchievementsScreen(
                onBack = { navController.popBackStack() },
                onYearReview = { navController.navigate(Route.YearReview) },
                onReminders = { navController.navigate(Route.Reminders) },
            )
        }
        composable<Route.YearReview> {
            de.tadris.fitness.ui.motivation.YearReviewScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Reminders> {
            de.tadris.fitness.ui.motivation.RemindersScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.History> {
            de.tadris.fitness.ui.passada.HistoryScreen(
                onWorkoutClick = { w -> navController.navigate(Route.ShowWorkout(w.id)) },
                onTab = openTab,
                onNewActivity = { showNewActivity = true },
            )
        }
        composable<Route.Appearance> {
            de.tadris.fitness.ui.passada.AppearanceScreen(
                onBack = { navController.popBackStack() },
                onProfile = { navController.navigate(Route.ProfileSettings) },
                onInterface = { navController.navigate(Route.InterfaceSettings) },
            )
        }
        composable<Route.StepsOverview> {
            StepsSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.WorkoutStatistics> {
            de.tadris.fitness.ui.passada.PassadaStatsScreen(onTab = openTab, onNewActivity = { showNewActivity = true })
        }
        composable<Route.ActiveMinuteStats> {
            ActiveMinuteStatsScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.ShowWorkoutFullscreenMap> { backStackEntry ->
            ShowWorkoutFullscreenMapScreen(
                id = backStackEntry.toRoute<Route.ShowWorkoutFullscreenMap>().id,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.ShowWorkoutMapDiagram> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.ShowWorkoutMapDiagram>()
            ShowWorkoutMapDiagramScreen(
                id = route.id,
                diagramType = route.diagramType,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.EditWorkoutStartEnd> { backStackEntry ->
            EditWorkoutStartEndScreen(
                id = backStackEntry.toRoute<Route.EditWorkoutStartEnd>().id,
                onBack = { navController.popBackStack() },
                onWorkoutModified = { navController.popBackStack() },
            )
        }
        composable<Route.ShareWorkout> { backStackEntry ->
            ShareWorkoutScreen(
                id = backStackEntry.toRoute<Route.ShareWorkout>().id,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.EnterWorkout> { backStackEntry ->
            EnterWorkoutScreen(
                id = backStackEntry.toRoute<Route.EnterWorkout>().id,
                onBack = { navController.popBackStack() },
                onSaved = { workoutId ->
                    navController.navigate(Route.ShowWorkout(workoutId)) {
                        popUpTo(Route.Dashboard)
                    }
                },
                onAddWorkoutType = { navController.navigate(Route.EditWorkoutType("")) },
            )
        }
        composable<Route.Settings> {
            de.tadris.fitness.ui.passada.PassadaProfileScreen(
                onTab = openTab,
                onNewActivity = { showNewActivity = true },
                onProfile = { navController.navigate(Route.ProfileSettings) },
                onRecording = { navController.navigate(Route.RecordingSettings) },
                onMap = { navController.navigate(Route.InterfaceSettings) },
                onSteps = { navController.navigate(Route.StepsOverview) },
                onAppearance = { navController.navigate(Route.Appearance) },
                onWorkoutTypes = { navController.navigate(Route.ManageWorkoutTypes) },
                onBackup = { navController.navigate(Route.BackupSettings) },
                onAbout = { navController.navigate(Route.About) },
                onAchievements = { navController.navigate(Route.Achievements) },
                onYearReview = { navController.navigate(Route.YearReview) },
                onReminders = { navController.navigate(Route.Reminders) },
                onSetup = { navController.navigate(Route.Onboarding) },
                onShoes = { navController.navigate(Route.Shoes) },
                onGuided = { navController.navigate(Route.Guided) },
                onRoutes = { navController.navigate(Route.FavoriteRoutes) },
                onHealth = { navController.navigate(Route.HealthConnect) },
            )
        }
        composable<Route.ProfileSettings> {
            ProfileSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.About> {
            de.tadris.fitness.ui.passada.PassadaAboutScreen(
                onBack = { navController.popBackStack() },
                onAdvanced = { navController.navigate(Route.DebugSettings) },
            )
        }
        composable<Route.DebugSettings> {
            DebugSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.BackupSettings> {
            BackupSettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToConfigureExportTargets = { sourceId ->
                    navController.navigate(Route.ConfigureExportTargets(sourceId))
                },
            )
        }
        composable<Route.ConfigureExportTargets> { backStackEntry ->
            ConfigureExportTargetsScreen(
                sourceId = backStackEntry.toRoute<Route.ConfigureExportTargets>().sourceId,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.InterfaceSettings> {
            InterfaceSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.RecordingSettings> {
            RecordingSettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToVoiceAnnouncements = {
                    navController.navigate(Route.VoiceAnnouncementsSettings)
                },
                onNavigateToIntervalSets = {
                    navController.navigate(Route.ManageIntervalSets)
                },
            )
        }
        composable<Route.ManageIntervalSets> {
            ManageIntervalSetsScreen(
                onBack = { navController.popBackStack() },
                onEditSet = { setId -> navController.navigate(Route.EditIntervalSet(setId)) },
            )
        }
        composable<Route.EditIntervalSet> { backStackEntry ->
            EditIntervalSetScreen(
                setId = backStackEntry.toRoute<Route.EditIntervalSet>().setId,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.VoiceAnnouncementsSettings> {
            VoiceAnnouncementsSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.ManageWorkoutTypes> {
            ManageWorkoutTypesScreen(
                onBack = { navController.popBackStack() },
                onEditType = { typeId ->
                    navController.navigate(Route.EditWorkoutType(typeId ?: ""))
                },
            )
        }
        composable<Route.EditWorkoutType> { backStackEntry ->
            EditWorkoutTypeScreen(
                typeId = backStackEntry.toRoute<Route.EditWorkoutType>().typeId,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Route.Recording> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.Recording>()
            RecordingRoute(
                workoutTypeId = route.workoutTypeId,
                isLaunchAction = route.isLaunchAction,
                onFinish = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(Route.RecordingSettings) },
                onNavigateToIntervalSets = { navController.navigate(Route.ManageIntervalSets) },
            )
        }
        composable<Route.ShowWorkout> { backStackEntry ->
            ShowWorkoutScreen(
                id = backStackEntry.toRoute<Route.ShowWorkout>().id,
                onBack = { navController.popBackStack() },
                onShowFullscreenMap = { workoutId ->
                    navController.navigate(Route.ShowWorkoutFullscreenMap(workoutId))
                },
                onShowDiagram = { workoutId, diagramType ->
                    navController.navigate(Route.ShowWorkoutMapDiagram(workoutId, diagramType))
                },
                onEditStartEnd = { workoutId ->
                    navController.navigate(Route.EditWorkoutStartEnd(workoutId))
                },
                onEditWorkout = { workoutId ->
                    navController.navigate(Route.EnterWorkout(workoutId))
                },
                onShareWorkout = { workoutId ->
                    navController.navigate(Route.ShareWorkout(workoutId))
                },
                onResumeWorkout = { workout ->
                    Instance.getInstance(context).db.workoutDao().resumeWorkout(workout.id)
                    navController.navigate(Route.Recording(workout.getWorkoutType(context).id))
                },
            )
        }
    }
}


/** Último tipo de atividade gravado (para pré-selecionar na folha Nova atividade). */
private fun mutableLastType(context: android.content.Context): WorkoutType? = runCatching {
    Instance.getInstance(context).db.workoutDao().getLastWorkout()?.getWorkoutType(context)
        ?: Instance.getInstance(context).userPreferences.mainActivityTypeId.takeIf { it.isNotEmpty() }
            ?.let { de.tadris.fitness.data.WorkoutTypeManager.getInstance().getWorkoutTypeById(context, it) }
}.getOrNull()
