package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitEntity
import com.example.data.HabitFrequency
import com.example.domain.HabitStyleRegistry

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    editingHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existing: HabitEntity?,
        name: String,
        description: String,
        frequency: HabitFrequency,
        targetPerPeriod: Int,
        unitLabel: String,
        iconKey: String,
        colorKey: String
    ) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingHabit) { mutableStateOf(editingHabit?.name.orEmpty()) }
    var description by remember(editingHabit) { mutableStateOf(editingHabit?.description.orEmpty()) }
    var frequency by remember(editingHabit) {
        mutableStateOf(HabitFrequency.fromName(editingHabit?.frequency ?: HabitFrequency.DAILY.name))
    }
    var target by remember(editingHabit) { mutableIntStateOf(editingHabit?.targetPerPeriod ?: 1) }
    var unitLabel by remember(editingHabit) { mutableStateOf(editingHabit?.unitLabel ?: "time") }
    var iconKey by remember(editingHabit) { mutableStateOf(editingHabit?.iconKey ?: "leaf") }
    var colorKey by remember(editingHabit) { mutableStateOf(editingHabit?.colorKey ?: "emerald") }
    val accent = HabitStyleRegistry.colorFor(colorKey)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (editingHabit == null) R.string.add_habit else R.string.edit_habit),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (editingHabit != null) {
                    TextButton(
                        onClick = {
                            onDelete(editingHabit.id)
                            onDismiss()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_habit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.content_desc_delete),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("Habit name") },
                placeholder = { Text("e.g., Read 20 pages, Meditate") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(80) },
                label = { Text("Note or cue (optional)") },
                placeholder = { Text("e.g., Right after morning coffee") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Frequency selector: Daily vs Weekly
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Goal cadence",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitFrequency.entries.forEach { freq ->
                        val selected = frequency == freq
                        FilterChip(
                            selected = selected,
                            onClick = {
                                frequency = freq
                                if (freq == HabitFrequency.WEEKLY && target == 1) target = 3
                            },
                            label = { Text(freq.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.18f),
                                selectedLabelColor = accent
                            ),
                            modifier = Modifier.testTag("frequency_chip_${freq.name.lowercase()}")
                        )
                    }
                }
            }

            // Target stepper + unit label
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (frequency == HabitFrequency.DAILY) "Daily target" else "Days per week",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (frequency == HabitFrequency.DAILY) {
                                if (target == 1) "Simple check-off once a day" else "Log $target $unitLabel each day"
                            } else {
                                "Complete on $target days each week"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val maxTarget = if (frequency == HabitFrequency.WEEKLY) 7 else 99
                        IconButton(
                            onClick = { if (target > 1) target-- },
                            enabled = target > 1,
                            modifier = Modifier.testTag("habit_target_dec")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.content_desc_decrement))
                        }
                        Text(
                            text = "$target",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (target < maxTarget) target++ },
                            enabled = target < maxTarget,
                            modifier = Modifier.testTag("habit_target_inc")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.content_desc_increment))
                        }
                    }
                }
            }

            if (frequency == HabitFrequency.DAILY && target > 1) {
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it.take(18) },
                    label = { Text("Unit label") },
                    placeholder = { Text("pages, min, reps, km") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Accent color picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitStyleRegistry.colors.forEach { option ->
                        val selected = option.key == colorKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(option.color)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                )
                                .clickable { colorKey = option.key }
                                .semantics { contentDescription = option.label }
                                .testTag("color_option_${option.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Icon picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitStyleRegistry.icons.forEach { option ->
                        val selected = option.key == iconKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = accent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable { iconKey = option.key }
                                .semantics { contentDescription = option.label },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        onSave(editingHabit, name, description, frequency, target, unitLabel, iconKey, colorKey)
                        onDismiss()
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_habit_button")
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
