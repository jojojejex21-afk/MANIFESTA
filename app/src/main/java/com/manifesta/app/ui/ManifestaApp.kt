package com.manifesta.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.manifesta.app.R
import com.manifesta.app.ui.affirmations.AffirmationsScreen
import com.manifesta.app.ui.backup.BackupScreen
import com.manifesta.app.ui.breathing.BreathingScreen
import com.manifesta.app.ui.ketertarikan.KetertarikanScreen
import com.manifesta.app.ui.frequency.FrequencyScreen
import com.manifesta.app.ui.calendar.ProgressCalendarScreen
import com.manifesta.app.ui.challenge.ChallengeScreen
import com.manifesta.app.ui.goals.GoalEditorScreen
import com.manifesta.app.ui.goals.GoalProgressScreen
import com.manifesta.app.ui.goals.GoalsListScreen
import com.manifesta.app.ui.habits.HabitsScreen
import com.manifesta.app.ui.journal.JournalEditorScreen
import com.manifesta.app.ui.journal.JournalListScreen
import com.manifesta.app.ui.method369.Method369Screen
import com.manifesta.app.ui.learning.AcademyLessonScreen
import com.manifesta.app.ui.learning.AcademyListScreen
import com.manifesta.app.ui.learning.GuideItemScreen
import com.manifesta.app.ui.learning.GuideListScreen
import com.manifesta.app.ui.model.FeatureItem
import com.manifesta.app.ui.reminders.ReminderEditorScreen
import com.manifesta.app.ui.reminders.RemindersScreen
import com.manifesta.app.ui.ritual.RitualScreen
import com.manifesta.app.ui.mood.MoodScreen
import com.manifesta.app.ui.navigation.Routes
import com.manifesta.app.ui.navigation.TopLevelDestination
import com.manifesta.app.ui.screens.ManifestScreen
import com.manifesta.app.ui.screens.ProgressScreen
import com.manifesta.app.ui.screens.SettingsScreen
import com.manifesta.app.ui.screens.TodayScreen
import com.manifesta.app.ui.screens.WellnessScreen
import com.manifesta.app.ui.security.JournalGate
import com.manifesta.app.ui.visualization.VisualizationListScreen
import com.manifesta.app.ui.visualization.VisualizationPlayerScreen
import kotlinx.coroutines.launch

@Composable
fun ManifestaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null ||
        TopLevelDestination.entries.any { it.route == currentRoute }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Fitur yang sudah aktif membuka layarnya; sisanya menampilkan "segera hadir".
    val onFeatureClick: (FeatureItem) -> Unit = { item ->
        val route = Routes.forFeature(item.id)
        if (route != null) {
            navController.navigate(route)
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    context.getString(
                        R.string.feature_coming_soon_message,
                        context.getString(item.title)
                    )
                )
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    val label = stringResource(destination.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.icon,
                                contentDescription = null
                            )
                        },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.TODAY.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(120)) }
        ) {
            composable(TopLevelDestination.TODAY.route) {
                TodayScreen(
                    onFeatureClick = onFeatureClick,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(TopLevelDestination.MANIFEST.route) { ManifestScreen(onFeatureClick) }
            composable(TopLevelDestination.WELLNESS.route) { WellnessScreen(onFeatureClick) }
            composable(TopLevelDestination.PROGRESS.route) { ProgressScreen(onFeatureClick) }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) }
                )
            }
            composable(Routes.BACKUP) {
                BackupScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.AFFIRMATIONS) {
                AffirmationsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.METHOD369) {
                Method369Screen(onBack = { navController.popBackStack() })
            }
            composable(Routes.REMINDERS) {
                RemindersScreen(
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.reminderEdit()) },
                    onOpen = { id -> navController.navigate(Routes.reminderEdit(id)) }
                )
            }
            composable(
                route = Routes.REMINDER_EDIT,
                arguments = listOf(
                    navArgument(Routes.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getLong(Routes.ARG_ID) ?: -1L
                ReminderEditorScreen(
                    reminderId = id.takeIf { it >= 0 },
                    onClose = { navController.popBackStack() }
                )
            }
            composable(Routes.CALENDAR) {
                ProgressCalendarScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.RITUAL) {
                RitualScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.HABITS) {
                HabitsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ACADEMY) {
                AcademyListScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { index -> navController.navigate(Routes.academyLesson(index)) }
                )
            }
            composable(
                route = Routes.ACADEMY_LESSON,
                arguments = listOf(navArgument(Routes.ARG_INDEX) { type = NavType.IntType })
            ) { entry ->
                AcademyLessonScreen(
                    index = entry.arguments?.getInt(Routes.ARG_INDEX) ?: 0,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.GUIDE) {
                GuideListScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { index -> navController.navigate(Routes.guideItem(index)) }
                )
            }
            composable(
                route = Routes.GUIDE_ITEM,
                arguments = listOf(navArgument(Routes.ARG_INDEX) { type = NavType.IntType })
            ) { entry ->
                GuideItemScreen(
                    index = entry.arguments?.getInt(Routes.ARG_INDEX) ?: 0,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.VISUALIZATIONS) {
                VisualizationListScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { index -> navController.navigate(Routes.visualization(index)) }
                )
            }
            composable(
                route = Routes.VISUALIZATION,
                arguments = listOf(navArgument(Routes.ARG_INDEX) { type = NavType.IntType })
            ) { entry ->
                VisualizationPlayerScreen(
                    index = entry.arguments?.getInt(Routes.ARG_INDEX) ?: 0,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.CHALLENGE,
                arguments = listOf(navArgument(Routes.ARG_TYPE) { type = NavType.StringType })
            ) { entry ->
                ChallengeScreen(
                    type = Routes.challengeTypeFrom(entry.arguments?.getString(Routes.ARG_TYPE)),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.BREATHING) {
                BreathingScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.FREQUENCY) {
                FrequencyScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.KETERTARIKAN) {
                KetertarikanScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.MOOD) {
                MoodScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GOALS) {
                GoalsListScreen(
                    onBack = { navController.popBackStack() },
                    onNewGoal = { navController.navigate(Routes.goalEdit()) },
                    onOpenGoal = { id -> navController.navigate(Routes.goalEdit(id)) }
                )
            }
            composable(Routes.GOAL_PROGRESS) {
                GoalProgressScreen(
                    onBack = { navController.popBackStack() },
                    onOpenGoal = { id -> navController.navigate(Routes.goalEdit(id)) }
                )
            }
            composable(
                route = Routes.GOAL_EDIT,
                arguments = listOf(
                    navArgument(Routes.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getLong(Routes.ARG_ID) ?: -1L
                GoalEditorScreen(
                    goalId = id.takeIf { it >= 0 },
                    onClose = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.JOURNAL_LIST,
                arguments = listOf(navArgument(Routes.ARG_TYPE) { type = NavType.StringType })
            ) { entry ->
                val journalType = Routes.journalTypeFrom(entry.arguments?.getString(Routes.ARG_TYPE))
                JournalGate(onBack = { navController.popBackStack() }) {
                    JournalListScreen(
                        type = journalType,
                        onBack = { navController.popBackStack() },
                        onNewEntry = { navController.navigate(Routes.journalEdit(journalType)) },
                        onOpenEntry = { id -> navController.navigate(Routes.journalEdit(journalType, id)) }
                    )
                }
            }
            composable(
                route = Routes.JOURNAL_EDIT,
                arguments = listOf(
                    navArgument(Routes.ARG_TYPE) { type = NavType.StringType },
                    navArgument(Routes.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val journalType = Routes.journalTypeFrom(entry.arguments?.getString(Routes.ARG_TYPE))
                val id = entry.arguments?.getLong(Routes.ARG_ID) ?: -1L
                JournalGate(onBack = { navController.popBackStack() }) {
                    JournalEditorScreen(
                        type = journalType,
                        entryId = id.takeIf { it >= 0 },
                        onClose = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
