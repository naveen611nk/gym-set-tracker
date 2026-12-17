package com.gymsettracker.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.domain.OverloadAdvisor
import com.gymsettracker.app.ui.components.BodyWeightDialog
import com.gymsettracker.app.ui.components.CategoryBadge
import com.gymsettracker.app.ui.components.EditLoggedSetDialog
import com.gymsettracker.app.ui.components.GymCard
import com.gymsettracker.app.ui.components.NumberInputDialog
import com.gymsettracker.app.ui.components.RestTimerCard
import com.gymsettracker.app.ui.state.GymUiState
import com.gymsettracker.app.ui.theme.BackgroundLight
import com.gymsettracker.app.ui.theme.CardBorder
import com.gymsettracker.app.ui.theme.CardWhite
import com.gymsettracker.app.ui.theme.DangerRed
import com.gymsettracker.app.ui.theme.DangerTint
import com.gymsettracker.app.ui.theme.EmeraldBorder
import com.gymsettracker.app.ui.theme.EmeraldDark
import com.gymsettracker.app.ui.theme.EmeraldPrimary
import com.gymsettracker.app.ui.theme.EmeraldTint
import com.gymsettracker.app.ui.theme.SubtleSurface
import com.gymsettracker.app.ui.theme.TextMuted
import com.gymsettracker.app.ui.theme.TextPrimary
import com.gymsettracker.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActiveWorkoutScreen(
    uiState: GymUiState,
    needsNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onUpdateBodyWeight: (Double) -> Unit,
    onToggleKeepScreenAwake: (Boolean) -> Unit,
    onSelectExercise: (Long) -> Unit,
    onAdjustWeight: (Double) -> Unit,
    onSetExactWeight: (Double) -> Unit,
    onAdjustReps: (Int) -> Unit,
    onSetExactReps: (Int) -> Unit,
    onSelectWeightStep: (Double) -> Unit,
    onRecordSet: () -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onSkipRestTimer: () -> Unit,
    onDismissCompletedTimer: () -> Unit,
    onEditLoggedSet: (LoggedSetEntity, Double, Int) -> Unit,
    onDeleteLoggedSet: (LoggedSetEntity) -> Unit,
    onResetDayWorkout: () -> Unit,
    onCopyWorkoutSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showBodyWeightDialog by remember { mutableStateOf(false) }
    var editingSet by remember { mutableStateOf<LoggedSetEntity?>(null) }
    var showWeightInputDialog by remember { mutableStateOf(false) }
    var showRepsInputDialog by remember { mutableStateOf(false) }
    var dayMenuExpanded by remember { mutableStateOf(false) }
    var confirmResetArmed by remember { mutableStateOf(false) }

    LaunchedEffect(confirmResetArmed) {
        if (confirmResetArmed) {
            delay(4_000L)
            confirmResetArmed = false
        }
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Gym Set Tracker",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Live session badge
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(EmeraldTint)
                                    .border(1.dp, EmeraldBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary)
                                )
                                Text(
                                    text = "Live session",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldDark
                                )
                            }

                            Text(
                                text = uiState.todayDateIso,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    // Editable Body Weight Pill
                    Surface(
                        onClick = { showBodyWeightDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${OverloadAdvisor.formatWeight(uiState.profile.bodyWeightKg)} kg",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit body weight",
                                tint = EmeraldDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Workout Day Switcher Dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { dayMenuExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WORKOUT DAY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextMuted
                                )
                                Text(
                                    text = uiState.activeDay?.name ?: "Select workout day",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Switch workout day",
                                tint = TextSecondary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = dayMenuExpanded,
                        onDismissRequest = { dayMenuExpanded = false },
                        modifier = Modifier.background(CardWhite)
                    ) {
                        uiState.days.forEach { day ->
                            val isSelected = day.id == uiState.activeDay?.id
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = day.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) EmeraldDark else TextPrimary
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    dayMenuExpanded = false
                                    onSelectDay(day.id)
                                }
                            )
                        }
                    }
                }

                // Keep screen awake toggle row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Keep screen awake during live workout",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.profile.keepScreenAwake,
                            onCheckedChange = onToggleKeepScreenAwake,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CardWhite,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }

                if (needsNotificationPermission) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldTint,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = EmeraldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Enable notifications for lock-screen rest alerts",
                                    fontSize = 12.sp,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("Allow", fontWeight = FontWeight.Bold, color = EmeraldDark)
                            }
                        }
                    }
                }
            }
        }

        // Workout Progress Bar Card
        item {
            val totalSets = uiState.todayTotalTargetSetsCount
            val completedSets = uiState.todayCompletedSetsCount
            val progress = if (totalSets > 0) completedSets.toFloat() / totalSets.toFloat() else 0f

            GymCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Workout progress",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.todayTotalVolumeKg > 0.0) {
                            Text(
                                text = "${OverloadAdvisor.formatWeight(uiState.todayTotalVolumeKg)} kg vol",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldTint)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$completedSets/$totalSets sets",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDark
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = EmeraldPrimary,
                    trackColor = SubtleSurface,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Rest Timer Card (visible while running or just finished)
        if (uiState.restTimer.isRunning || !uiState.restTimer.justCompletedLabel.isNullOrBlank()) {
            item {
                RestTimerCard(
                    timerState = uiState.restTimer,
                    onAdjustSeconds = onAdjustRestTimer,
                    onSkip = onSkipRestTimer,
                    onDismissCompleted = onDismissCompletedTimer
                )
            }
        }

        // Current Exercise Card
        item {
            val current = uiState.currentExercise
            if (current == null) {
                GymCard {
                    Text(
                        text = "No exercises in this workout day yet.",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Open the Routine tab below to add exercises.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            } else {
                val nextSetNumber = uiState.currentExerciseCompletedSets + 1
                val isTargetMet = uiState.currentExerciseCompletedSets >= current.targetSets
                val setStatusLabel = if (!isTargetMet) {
                    "Set $nextSetNumber of ${current.targetSets}"
                } else {
                    "Bonus set $nextSetNumber · Target ${current.targetSets} done ✓"
                }

                GymCard(
                    borderColor = if (isTargetMet) EmeraldBorder else CardBorder,
                    borderWidth = if (isTargetMet) 1.5.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "CURRENT EXERCISE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldDark
                            )
                            Text(
                                text = current.name,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        CategoryBadge(category = current.category)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SubtleSurface)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = setStatusLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Target: ${current.repRange} reps · Rest ${current.restSeconds}s",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    // Progressive Overload Hint
                    if (!uiState.overloadHint.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldTint)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = EmeraldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = uiState.overloadHint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmeraldDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Weight Stepper Header + Step Size Toggle (0.5 / 2.5 kg)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Weight (kg)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5, 2.5).forEach { step ->
                                val selected = kotlin.math.abs(uiState.profile.weightStepKg - step) < 0.01
                                Surface(
                                    onClick = { onSelectWeightStep(step) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) EmeraldTint else SubtleSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) EmeraldPrimary else CardBorder
                                    )
                                ) {
                                    Text(
                                        text = "${OverloadAdvisor.formatWeight(step)} kg step",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) EmeraldDark else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val weightStep = uiState.profile.weightStepKg
                    StepperRow(
                        valueText = "${OverloadAdvisor.formatWeight(uiState.inputWeightKg)} kg",
                        onMinus = { onAdjustWeight(-weightStep) },
                        onPlus = { onAdjustWeight(weightStep) },
                        onValueClick = { showWeightInputDialog = true }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Reps",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StepperRow(
                        valueText = "${uiState.inputReps} reps",
                        onMinus = { onAdjustReps(-1) },
                        onPlus = { onAdjustReps(1) },
                        onValueClick = { showRepsInputDialog = true }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRecordSet()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = CardWhite
                        )
                    ) {
                        Text(
                            text = "Record set & guide next",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Today's Exercise List
        if (uiState.exercisesForActiveDay.isNotEmpty()) {
            item {
                GymCard {
                    Text(
                        text = "Today's exercises",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.exercisesForActiveDay.forEach { item ->
                            val isDone = item.completedSets >= item.exercise.targetSets
                            val rowBg = if (item.isCurrent) EmeraldTint else SubtleSurface
                            val rowBorder = if (item.isCurrent) EmeraldBorder else CardBorder

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowBg)
                                    .border(1.dp, rowBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.exercise.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.exercise.category.displayName} · ${item.exercise.repRange} reps",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (isDone) EmeraldPrimary else CardWhite)
                                            .border(
                                                1.dp,
                                                if (isDone) EmeraldPrimary else CardBorder,
                                                RoundedCornerShape(999.dp)
                                            )
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${item.completedSets}/${item.exercise.targetSets}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDone) CardWhite else TextPrimary
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onSelectExercise(item.exercise.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.isCurrent) EmeraldDark else CardBorder
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = CardWhite,
                                            contentColor = if (item.isCurrent) EmeraldDark else TextPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (item.isCurrent) "Active" else "Open",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recorded Sets Log
        item {
            GymCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recorded sets today",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedButton(
                        onClick = onCopyWorkoutSummary,
                        enabled = uiState.todaySets.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = EmeraldTint,
                            contentColor = EmeraldDark
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy Summary",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.todaySets.isEmpty()) {
                    Text(
                        text = "No sets logged today yet. Tap \"Record set & guide next\" above to begin.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    Column {
                        uiState.todaySets.forEachIndexed { index, set ->
                            if (index > 0) {
                                HorizontalDivider(color = CardBorder, thickness = 0.75.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${set.exerciseName} · Set ${set.setNumber} — ${OverloadAdvisor.formatWeight(set.weightKg)} kg × ${set.reps}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Logged at ${timeFormatter.format(Date(set.loggedAtMillis))}",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { editingSet = set },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit set",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteLoggedSet(set) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete set",
                                            tint = DangerRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    // Safe two-tap reset button
                    OutlinedButton(
                        onClick = {
                            if (confirmResetArmed) {
                                confirmResetArmed = false
                                onResetDayWorkout()
                            } else {
                                confirmResetArmed = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (confirmResetArmed) DangerRed else CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (confirmResetArmed) DangerRed else DangerTint,
                            contentColor = if (confirmResetArmed) CardWhite else DangerRed
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (confirmResetArmed) {
                                "Tap again to confirm reset"
                            } else {
                                "Reset this day's workout"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showBodyWeightDialog) {
        BodyWeightDialog(
            currentWeightKg = uiState.profile.bodyWeightKg,
            onDismiss = { showBodyWeightDialog = false },
            onSave = onUpdateBodyWeight
        )
    }

    editingSet?.let { target ->
        EditLoggedSetDialog(
            set = target,
            onDismiss = { editingSet = null },
            onSave = { w, r -> onEditLoggedSet(target, w, r) }
        )
    }

    if (showWeightInputDialog) {
        NumberInputDialog(
            title = "Enter Weight (kg)",
            initialValue = OverloadAdvisor.formatWeight(uiState.inputWeightKg),
            isDecimal = true,
            onDismiss = { showWeightInputDialog = false },
            onConfirm = { onSetExactWeight(it) }
        )
    }

    if (showRepsInputDialog) {
        NumberInputDialog(
            title = "Enter Reps",
            initialValue = uiState.inputReps.toString(),
            isDecimal = false,
            onDismiss = { showRepsInputDialog = false },
            onConfirm = { onSetExactReps(it.toInt()) }
        )
    }
}

@Composable
private fun StepperRow(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onValueClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onMinus,
            shape = RoundedCornerShape(12.dp),
            color = SubtleSurface,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease",
                    tint = TextPrimary
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onValueClick),
            shape = RoundedCornerShape(12.dp),
            color = BackgroundLight,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = valueText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Surface(
            onClick = onPlus,
            shape = RoundedCornerShape(12.dp),
            color = SubtleSurface,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase",
                    tint = TextPrimary
                )
            }
        }
    }
}
