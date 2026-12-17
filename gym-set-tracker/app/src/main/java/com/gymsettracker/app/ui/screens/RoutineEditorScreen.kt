package com.gymsettracker.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.ExerciseTemplateEntity
import com.gymsettracker.app.data.local.WorkoutDayEntity
import com.gymsettracker.app.ui.components.CategoryBadge
import com.gymsettracker.app.ui.components.GymCard
import com.gymsettracker.app.ui.state.GymUiState
import com.gymsettracker.app.ui.theme.BackgroundLight
import com.gymsettracker.app.ui.theme.CardBorder
import com.gymsettracker.app.ui.theme.CardWhite
import com.gymsettracker.app.ui.theme.DangerRed
import com.gymsettracker.app.ui.theme.EmeraldBorder
import com.gymsettracker.app.ui.theme.EmeraldDark
import com.gymsettracker.app.ui.theme.EmeraldPrimary
import com.gymsettracker.app.ui.theme.EmeraldTint
import com.gymsettracker.app.ui.theme.SubtleSurface
import com.gymsettracker.app.ui.theme.TextMuted
import com.gymsettracker.app.ui.theme.TextPrimary
import com.gymsettracker.app.ui.theme.TextSecondary

@Composable
fun RoutineEditorScreen(
    uiState: GymUiState,
    onAddDay: (String) -> Unit,
    onRenameDay: (WorkoutDayEntity, String) -> Unit,
    onDeleteDay: (WorkoutDayEntity) -> Unit,
    onMoveDay: (Long, Boolean) -> Unit,
    onAddExercise: (Long, String, ExerciseCategory, Int, String, Int) -> Unit,
    onUpdateExercise: (ExerciseTemplateEntity) -> Unit,
    onDeleteExercise: (ExerciseTemplateEntity) -> Unit,
    onMoveExercise: (Long, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDayId by remember(uiState.days, uiState.activeDay?.id) {
        mutableStateOf(uiState.activeDay?.id ?: uiState.days.firstOrNull()?.id)
    }
    val selectedDay = uiState.days.firstOrNull { it.id == selectedDayId } ?: uiState.days.firstOrNull()
    val exercises = selectedDay?.let { uiState.allExercisesByDayId[it.id].orEmpty() }.orEmpty()

    var showAddDayDialog by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<WorkoutDayEntity?>(null) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Routine Editor",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Customize split days, exercises, sets, reps & rest",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = { showAddDayDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Day", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        // Split Days List (select, rename, reorder, delete)
        item {
            GymCard {
                Text(
                    text = "Workout Split Days",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.days.forEachIndexed { index, day ->
                        val isSelected = day.id == selectedDay?.id
                        val count = uiState.allExercisesByDayId[day.id]?.size ?: 0
                        Surface(
                            onClick = { selectedDayId = day.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) EmeraldTint else SubtleSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) EmeraldBorder else CardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = day.name,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) EmeraldDark else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count exercises",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveDay(day.id, true) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move day up",
                                            tint = if (index > 0) TextSecondary else TextMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveDay(day.id, false) },
                                        enabled = index < uiState.days.lastIndex,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move day down",
                                            tint = if (index < uiState.days.lastIndex) TextSecondary else TextMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingDay = day },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Rename day",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    if (uiState.days.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteDay(day) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete day",
                                                tint = DangerRed,
                                                modifier = Modifier.size(17.dp)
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

        // Exercises Header for selected day
        if (selectedDay != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exercises · ${selectedDay.name}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showAddExerciseDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = EmeraldTint,
                            contentColor = EmeraldDark
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Exercise", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }

            if (exercises.isEmpty()) {
                item {
                    GymCard {
                        Text(
                            text = "No exercises added to this day yet.",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                itemsIndexed(exercises, key = { _, item -> item.id }) { index, exercise ->
                    GymCard {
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
                                    text = exercise.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CategoryBadge(category = exercise.category)
                                    Text(
                                        text = "${exercise.targetSets} sets × ${exercise.repRange} reps · ${exercise.restSeconds}s rest",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onMoveExercise(selectedDay.id, exercise.id, true) },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = if (index > 0) TextSecondary else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveExercise(selectedDay.id, exercise.id, false) },
                                enabled = index < exercises.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = if (index < exercises.lastIndex) TextSecondary else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { editingExercise = exercise },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit exercise",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteExercise(exercise) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete exercise",
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showAddDayDialog) {
        DayNameDialog(
            title = "Add Workout Day",
            initialName = "",
            onDismiss = { showAddDayDialog = false },
            onSave = { onAddDay(it) }
        )
    }

    editingDay?.let { target ->
        DayNameDialog(
            title = "Rename Workout Day",
            initialName = target.name,
            onDismiss = { editingDay = null },
            onSave = { onRenameDay(target, it) }
        )
    }

    if (showAddExerciseDialog && selectedDay != null) {
        ExerciseEditorDialog(
            title = "Add Exercise",
            initial = null,
            onDismiss = { showAddExerciseDialog = false },
            onSave = { name, cat, sets, reps, rest ->
                onAddExercise(selectedDay.id, name, cat, sets, reps, rest)
            }
        )
    }

    editingExercise?.let { target ->
        ExerciseEditorDialog(
            title = "Edit Exercise",
            initial = target,
            onDismiss = { editingExercise = null },
            onSave = { name, cat, sets, reps, rest ->
                onUpdateExercise(
                    target.copy(
                        name = name,
                        category = cat,
                        targetSets = sets,
                        repRange = reps,
                        restSeconds = rest
                    )
                )
            }
        )
    }
}

@Composable
private fun DayNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = { Text(title, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Day name (e.g., Sunday – Arms)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(name.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun ExerciseEditorDialog(
    title: String,
    initial: ExerciseTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (String, ExerciseCategory, Int, String, Int) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: ExerciseCategory.COMPOUND) }
    var setsText by remember { mutableStateOf((initial?.targetSets ?: 3).toString()) }
    var repRange by remember { mutableStateOf(initial?.repRange ?: "10–12") }
    var restText by remember {
        mutableStateOf((initial?.restSeconds ?: category.defaultRestSeconds).toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = { Text(title, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Category",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExerciseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (initial == null || restText == initial.category.defaultRestSeconds.toString()) {
                                    restText = cat.defaultRestSeconds.toString()
                                }
                            },
                            label = { Text(cat.displayName, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldTint,
                                selectedLabelColor = EmeraldDark
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it },
                        label = { Text("Sets") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repRange,
                        onValueChange = { repRange = it },
                        label = { Text("Reps (e.g. 10–12)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }

                OutlinedTextField(
                    value = restText,
                    onValueChange = { restText = it },
                    label = { Text("Rest duration (sec · ${category.recommendedRangeText})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val sets = setsText.toIntOrNull()?.coerceIn(1, 20) ?: 3
                    val rest = restText.toIntOrNull()?.coerceIn(15, 600) ?: category.defaultRestSeconds
                    if (trimmed.isNotEmpty()) {
                        onSave(trimmed, category, sets, repRange.trim().ifEmpty { "10–12" }, rest)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
