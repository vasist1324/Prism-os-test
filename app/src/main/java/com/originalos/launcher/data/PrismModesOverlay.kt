package com.originalos.launcher.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PrismModesOverlay(
    activeMode: PrismMode,
    onModeConfirmed: (PrismMode) -> Unit,
    onClose: () -> Unit
) {
    var selectedMode by remember(activeMode) {
        mutableStateOf(activeMode)
    }
    var modeAwaitingConfirmation by remember {
        mutableStateOf<PrismMode?>(null)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(24.dp)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(24.dp)
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Prism Modes",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Choose how your phone should adapt to you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PrismMode.entries.forEach { mode ->
            val isActive = mode == activeMode
            val isSelected = mode == selectedMode

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        } else {
                            Color.Transparent
                        },
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { selectedMode = mode }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (isActive) {
                        Text(
                            text = "ACTIVE",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Text(
                    text = mode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.padding(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onClose) {
                Text("Close")
            }

            TextButton(
                enabled = selectedMode != activeMode,
                onClick = {
                    modeAwaitingConfirmation = selectedMode
                }
            ) {
                Text("Switch mode")
            }
        }
    }

    modeAwaitingConfirmation?.let { requestedMode ->
        AlertDialog(
            onDismissRequest = {
                modeAwaitingConfirmation = null
            },
            title = {
                Text("Switch to ${requestedMode.title}?")
            },
            text = {
                Text(
                    "Prism will switch from ${activeMode.title} " +
                        "to ${requestedMode.title}. You can change modes again later."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onModeConfirmed(requestedMode)
                        modeAwaitingConfirmation = null
                        onClose()
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        modeAwaitingConfirmation = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
