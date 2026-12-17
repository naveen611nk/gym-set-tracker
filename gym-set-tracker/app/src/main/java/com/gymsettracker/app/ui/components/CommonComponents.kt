package com.gymsettracker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.domain.OverloadAdvisor
import com.gymsettracker.app.ui.theme.AbsBg
import com.gymsettracker.app.ui.theme.AbsText
import com.gymsettracker.app.ui.theme.CardBorder
import com.gymsettracker.app.ui.theme.CardWhite
import com.gymsettracker.app.ui.theme.CompoundBg
import com.gymsettracker.app.ui.theme.CompoundText
import com.gymsettracker.app.ui.theme.EmeraldPrimary
import com.gymsettracker.app.ui.theme.IsolationBg
import com.gymsettracker.app.ui.theme.IsolationText
import com.gymsettracker.app.ui.theme.TextPrimary
import com.gymsettracker.app.ui.theme.TextSecondary

@Composable
fun GymCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder,
    borderWidth: Dp = 1.dp,
    containerColor: Color = CardWhite,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun CategoryBadge(category: ExerciseCategory, modifier: Modifier = Modifier) {
    val (bg, fg) = when (category) {
        ExerciseCategory.COMPOUND -> CompoundBg to CompoundText
        ExerciseCategory.ISOLATION -> IsolationBg to IsolationText
        ExerciseCategory.ABS -> AbsBg to AbsText
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = category.displayName,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun BodyWeightDialog(
    currentWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var weightText by remember { mutableStateOf(OverloadAdvisor.formatWeight(currentWeightKg)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                text = "Body Weight (kg)",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Saved locally and included in workout summaries.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val current = weightText.toDoubleOrNull() ?: currentWeightKg
                            weightText = OverloadAdvisor.formatWeight((current - 0.5).coerceAtLeast(20.0))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("-0.5 kg")
                    }
                    OutlinedButton(
                        onClick = {
                            val current = weightText.toDoubleOrNull() ?: currentWeightKg
                            weightText = OverloadAdvisor.formatWeight((current + 0.5).coerceAtMost(300.0))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+0.5 kg")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = weightText.toDoubleOrNull()
                    if (parsed != null && parsed in 20.0..300.0) {
                        onSave(parsed)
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
fun EditLoggedSetDialog(
    set: LoggedSetEntity,
    onDismiss: () -> Unit,
    onSave: (Double, Int) -> Unit
) {
    var weightText by remember { mutableStateOf(OverloadAdvisor.formatWeight(set.weightKg)) }
    var repsText by remember { mutableStateOf(set.reps.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                text = "Edit ${set.exerciseName} · Set ${set.setNumber}",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    label = { Text("Reps") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toDoubleOrNull()
                    val r = repsText.toIntOrNull()
                    if (w != null && w >= 0.0 && r != null && r >= 1) {
                        onSave(w, r)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Update")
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
fun NumberInputDialog(
    title: String,
    initialValue: String,
    isDecimal: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = { Text(title, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    text.toDoubleOrNull()?.let {
                        onConfirm(it)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
