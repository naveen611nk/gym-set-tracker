package com.gymsettracker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymsettracker.app.timer.RestTimerAlertHelper
import com.gymsettracker.app.timer.RestTimerState
import com.gymsettracker.app.ui.theme.CardWhite
import com.gymsettracker.app.ui.theme.EmeraldBorder
import com.gymsettracker.app.ui.theme.EmeraldDark
import com.gymsettracker.app.ui.theme.EmeraldPrimary
import com.gymsettracker.app.ui.theme.EmeraldTint
import com.gymsettracker.app.ui.theme.TextPrimary
import com.gymsettracker.app.ui.theme.TextSecondary

@Composable
fun RestTimerCard(
    timerState: RestTimerState,
    onAdjustSeconds: (Int) -> Unit,
    onSkip: () -> Unit,
    onDismissCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (timerState.isRunning) {
        val progress = if (timerState.totalSeconds > 0) {
            timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
        } else {
            0f
        }

        GymCard(
            modifier = modifier,
            borderColor = EmeraldBorder,
            borderWidth = 1.5.dp,
            containerColor = EmeraldTint
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = EmeraldDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Rest Timer",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDark
                        )
                        if (timerState.nextPrompt.isNotBlank()) {
                            Text(
                                text = timerState.nextPrompt,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = RestTimerAlertHelper.formatDuration(timerState.remainingSeconds),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = EmeraldPrimary,
                trackColor = CardWhite,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAdjustSeconds(-15) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardWhite,
                        contentColor = TextPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text("-15s", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { onAdjustSeconds(15) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardWhite,
                        contentColor = TextPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text("+15s", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onSkip,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldDark,
                        contentColor = CardWhite
                    ),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text("Skip", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    } else if (!timerState.justCompletedLabel.isNullOrBlank()) {
        GymCard(
            modifier = modifier,
            borderColor = EmeraldPrimary,
            borderWidth = 1.5.dp,
            containerColor = EmeraldTint
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldDark
                    )
                    Text(
                        text = timerState.justCompletedLabel,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldDark,
                        fontSize = 14.sp
                    )
                }
                IconButton(
                    onClick = onDismissCompleted,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = EmeraldDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
