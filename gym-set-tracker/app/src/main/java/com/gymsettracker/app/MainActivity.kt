package com.gymsettracker.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymsettracker.app.ui.screens.ActiveWorkoutScreen
import com.gymsettracker.app.ui.screens.HistoryScreen
import com.gymsettracker.app.ui.screens.RoutineEditorScreen
import com.gymsettracker.app.ui.state.GymViewModel
import com.gymsettracker.app.ui.theme.BackgroundLight
import com.gymsettracker.app.ui.theme.CardWhite
import com.gymsettracker.app.ui.theme.EmeraldDark
import com.gymsettracker.app.ui.theme.EmeraldPrimary
import com.gymsettracker.app.ui.theme.EmeraldTint
import com.gymsettracker.app.ui.theme.GymSetTrackerTheme
import com.gymsettracker.app.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val viewModel: GymViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GymSetTrackerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.profile.keepScreenAwake) {
                    if (uiState.profile.keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                GymSetTrackerRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun GymSetTrackerRoot(viewModel: GymViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    var hasNotificationPermission by remember {
        mutableStateOf(checkNotificationPermission(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (!granted) {
            viewModel.showToast("Rest timer will run in-app; enable notifications in Settings for lock-screen alerts.")
        }
    }

    // Request POST_NOTIFICATIONS once gracefully on Android 13+
    var askedPermissionOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!askedPermissionOnce && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedPermissionOnce = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // SAF JSON Backup Export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val jsonText = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(jsonText.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file.")
                    }
                }.onSuccess {
                    viewModel.showToast("Backup JSON exported successfully")
                }.onFailure { err ->
                    viewModel.showToast("Export failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    // SAF JSON Backup Import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Unable to read selected file.")
                    }
                }.onSuccess { rawJson ->
                    viewModel.importBackupJson(rawJson)
                }.onFailure { err ->
                    viewModel.showToast("Import failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = CardWhite,
                tonalElevation = 2.dp
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldDark,
                    selectedTextColor = EmeraldDark,
                    indicatorColor = EmeraldTint,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.FitnessCenter, contentDescription = "Workout") },
                    label = { Text("Workout", fontWeight = FontWeight.SemiBold) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.EditCalendar, contentDescription = "Routine") },
                    label = { Text("Routine", fontWeight = FontWeight.SemiBold) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "History") },
                    label = { Text("History", fontWeight = FontWeight.SemiBold) },
                    colors = navColors
                )
            }
        }
    ) { innerPadding ->
        if (!uiState.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
        } else {
            when (selectedTab) {
                0 -> ActiveWorkoutScreen(
                    uiState = uiState,
                    needsNotificationPermission = !hasNotificationPermission &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onSelectDay = viewModel::selectDay,
                    onUpdateBodyWeight = viewModel::updateBodyWeight,
                    onToggleKeepScreenAwake = viewModel::toggleKeepScreenAwake,
                    onSelectExercise = viewModel::selectExercise,
                    onAdjustWeight = viewModel::adjustInputWeight,
                    onSetExactWeight = viewModel::setExactInputWeight,
                    onAdjustReps = viewModel::adjustInputReps,
                    onSetExactReps = viewModel::setExactInputReps,
                    onSelectWeightStep = viewModel::setWeightStep,
                    onRecordSet = viewModel::recordSetAndGuideNext,
                    onAdjustRestTimer = viewModel::adjustRestTimer,
                    onSkipRestTimer = viewModel::skipRestTimer,
                    onDismissCompletedTimer = viewModel::dismissCompletedTimerBanner,
                    onEditLoggedSet = viewModel::updateLoggedSet,
                    onDeleteLoggedSet = viewModel::deleteLoggedSet,
                    onResetDayWorkout = viewModel::resetTodayWorkout,
                    onCopyWorkoutSummary = {
                        copyTextToClipboard(context, viewModel.buildTodaySummaryText())
                        viewModel.showToast("Workout summary copied to clipboard")
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                1 -> RoutineEditorScreen(
                    uiState = uiState,
                    onAddDay = viewModel::addDay,
                    onRenameDay = viewModel::renameDay,
                    onDeleteDay = viewModel::deleteDay,
                    onMoveDay = viewModel::moveDay,
                    onAddExercise = viewModel::addExercise,
                    onUpdateExercise = viewModel::updateExercise,
                    onDeleteExercise = viewModel::deleteExercise,
                    onMoveExercise = viewModel::moveExercise,
                    modifier = Modifier.padding(innerPadding)
                )

                2 -> HistoryScreen(
                    uiState = uiState,
                    onCopySessionSummary = { item ->
                        copyTextToClipboard(context, viewModel.buildSessionSummaryText(item))
                        viewModel.showToast("Session summary copied to clipboard")
                    },
                    onExportJsonBackup = {
                        val fileName = "gym-set-tracker-backup-${LocalDate.now()}.json"
                        exportLauncher.launch(fileName)
                    },
                    onImportJsonBackup = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

private fun checkNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Workout Summary", text))
}
