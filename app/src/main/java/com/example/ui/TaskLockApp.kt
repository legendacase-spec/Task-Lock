package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.AppThemeMode
import com.example.ui.components.PhotoProofSheet
import com.example.ui.components.ReflectionNoteDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.TaskLockTheme

private object TaskLockRoutes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val mainTabs = listOf(
    NavTab(TaskLockRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(TaskLockRoutes.TASKS, R.string.nav_tasks, Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    NavTab(TaskLockRoutes.PROGRESS, R.string.nav_insights, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
)

@Composable
fun TaskLockApp(viewModel: TaskLockViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TaskLockRoutes.HOME
    val lifecycleOwner = LocalLifecycleOwner.current

    var photoTargetItem by remember { mutableStateOf<TodayTaskItem?>(null) }
    var noteTargetItem by remember { mutableStateOf<TodayTaskItem?>(null) }
    var activePickerTaskId by remember { mutableStateOf<Long?>(null) }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val taskId = activePickerTaskId
        activePickerTaskId = null
        if (uri != null && taskId != null) {
            viewModel.onPickedPhotoProof(taskId, uri)
        }
    }

    // Delegated system camera capture via FileProvider (no CAMERA permission needed)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        viewModel.onCameraProofResult(success)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val useDarkTheme = when (state.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val showChrome = currentRoute != TaskLockRoutes.SETTINGS

    TaskLockTheme(darkTheme = useDarkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar {
                            mainTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (showChrome && useRail) {
                        NavigationRail {
                            mainTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = TaskLockRoutes.HOME,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(TaskLockRoutes.HOME) {
                            HomeScreen(
                                state = state,
                                onToggleTask = viewModel::toggleTask,
                                onUnlockClick = viewModel::unlockPhone,
                                onLockNowClick = viewModel::lockPhoneNow,
                                onOpenSettings = { navController.navigate(TaskLockRoutes.SETTINGS) },
                                onOpenTasksTab = {
                                    navController.navigate(TaskLockRoutes.TASKS) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onPhotoProofRequested = { photoTargetItem = it },
                                onNoteRequested = { noteTargetItem = it },
                                onClaimMonthlyBonus = viewModel::claimMonthlyReward,
                                onDismissCoachBanner = viewModel::dismissCoachBanner,
                            )
                        }
                        composable(TaskLockRoutes.TASKS) {
                            TasksScreen(
                                state = state,
                                onToggleTask = viewModel::toggleTask,
                                onTogglePin = viewModel::togglePinToToday,
                                onPhotoProofRequested = { photoTargetItem = it },
                                onNoteRequested = { noteTargetItem = it },
                                onAddCustomTask = viewModel::addCustomTask,
                                onDeleteCustomTask = viewModel::deleteCustomTask,
                            )
                        }
                        composable(TaskLockRoutes.PROGRESS) {
                            ProgressScreen(
                                state = state,
                                onClaimMonthlyBonus = viewModel::claimMonthlyReward,
                                onOpenSettings = { navController.navigate(TaskLockRoutes.SETTINGS) },
                            )
                        }
                        composable(TaskLockRoutes.SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onLockModeChange = viewModel::setLockMode,
                                onToggleLockedApp = viewModel::toggleLockedApp,
                                onRefreshApps = viewModel::refreshInstalledApps,
                                onWeekdayGoalChange = viewModel::setWeekdayRequiredTasks,
                                onWeekendGoalChange = viewModel::setWeekendRequiredTasks,
                                onHardModeChange = viewModel::setHardModeEnabled,
                                onThemeModeChange = viewModel::setThemeMode,
                                onNotificationsChange = viewModel::setNotificationsEnabled,
                                onSendTestReminder = viewModel::sendGentleReminderNow,
                                onLockPhoneNow = viewModel::lockPhoneNow,
                            )
                        }
                    }
                }
            }
        }

        // Photo proof sheet
        photoTargetItem?.let { item ->
            PhotoProofSheet(
                taskTitle = item.task.title,
                existingPhotoPath = item.completion?.photoPath,
                onTakePhoto = {
                    val uri = viewModel.prepareCameraProof(item.task.id)
                    cameraLauncher.launch(uri)
                },
                onPickFromGallery = {
                    activePickerTaskId = item.task.id
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onRemovePhoto = { viewModel.removePhotoProof(item.task.id) },
                onDismiss = { photoTargetItem = null },
            )
        }

        // Reflection note dialog
        noteTargetItem?.let { item ->
            ReflectionNoteDialog(
                taskTitle = item.task.title,
                initialNote = item.completion?.note.orEmpty(),
                onSave = { note ->
                    viewModel.saveTaskNote(item.task.id, note)
                    noteTargetItem = null
                },
                onDismiss = { noteTargetItem = null },
            )
        }
    }
}
