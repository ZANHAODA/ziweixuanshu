package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Gender
import com.example.engine.BaZiCalculator
import com.example.engine.EarthlyBranch
import com.example.engine.LunarCalendarConverter
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.ActiveBirthInput

@Composable
fun ProfileEditorDialog(
    initialInput: ActiveBirthInput?,
    isEditingExisting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        gender: Gender,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        birthPlace: String,
        notes: String,
    ) -> Unit,
) {
    val astroColors = LocalAstroColors.current
    var name by remember { mutableStateOf(if (isEditingExisting) initialInput?.name.orEmpty() else "") }
    var gender by remember { mutableStateOf(initialInput?.gender ?: Gender.MALE) }
    var year by remember { mutableIntStateOf(initialInput?.year ?: 1995) }
    var month by remember { mutableIntStateOf(initialInput?.month ?: 8) }
    var day by remember { mutableIntStateOf(initialInput?.day ?: 18) }
    var hour by remember { mutableIntStateOf(initialInput?.hour ?: 10) }
    var minute by remember { mutableIntStateOf(initialInput?.minute ?: 30) }
    var birthPlace by remember { mutableStateOf(if (isEditingExisting) initialInput?.birthPlace.orEmpty() else "") }
    var notes by remember { mutableStateOf(if (isEditingExisting) initialInput?.notes.orEmpty() else "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val maxDay = LunarCalendarConverter.maxDaysInMonth(year, month)
    val safeDay = day.coerceIn(1, maxDay)
    val previewLunar = remember(year, month, safeDay, hour) {
        LunarCalendarConverter.solarToLunar(year, month, safeDay, hour)
    }
    val previewBaZi = remember(year, month, safeDay, hour, gender) {
        BaZiCalculator.calculate(year, month, safeDay, hour, gender)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isEditingExisting) "编辑命例档案" else "新建生辰排盘",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Live Preview Banner
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "实时历法换算 · ${previewLunar.fullLunarLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "四柱：${previewBaZi.yearPillar.ganZhi}  ${previewBaZi.monthPillar.ganZhi}  ${previewBaZi.dayPillar.ganZhi}  ${previewBaZi.hourPillar.ganZhi}  （生肖${previewBaZi.zodiac}）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= 40) name = it
                            validationError = null
                        },
                        label = { Text("命主姓名或称呼 *") },
                        placeholder = { Text("例如：本人命盘、张明远") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input"),
                    )

                    // Gender selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Gender.entries.forEach { option ->
                            val selected = gender == option
                            FilterChip(
                                selected = selected,
                                onClick = { gender = option },
                                label = {
                                    Text(
                                        text = option.label,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gender_${option.name.lowercase()}"),
                            )
                        }
                    }

                    Text(
                        text = "公历出生日期",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NumericStepperField(
                            label = "年",
                            value = year,
                            range = 1901..2099,
                            onValueChange = {
                                year = it
                                day = day.coerceIn(1, LunarCalendarConverter.maxDaysInMonth(it, month))
                            },
                            modifier = Modifier.weight(1.3f),
                        )
                        NumericStepperField(
                            label = "月",
                            value = month,
                            range = 1..12,
                            onValueChange = {
                                month = it
                                day = day.coerceIn(1, LunarCalendarConverter.maxDaysInMonth(year, it))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        NumericStepperField(
                            label = "日",
                            value = safeDay,
                            range = 1..maxDay,
                            onValueChange = { day = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "出生时间（24小时制）或快捷选择时辰",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NumericStepperField(
                            label = "时",
                            value = hour,
                            range = 0..23,
                            onValueChange = { hour = it },
                            modifier = Modifier.weight(1f),
                        )
                        NumericStepperField(
                            label = "分",
                            value = minute,
                            range = 0..59,
                            onValueChange = { minute = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Quick 12 Shichen selector
                    val activeShichen = EarthlyBranch.fromHour(hour)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EarthlyBranch.entries.forEachIndexed { idx, branch ->
                            val targetHour = if (idx == 0) 0 else idx * 2
                            FilterChip(
                                selected = activeShichen == branch,
                                onClick = {
                                    hour = targetHour
                                    minute = 0
                                },
                                label = {
                                    Text(
                                        text = "${branch.shichenLabel}(${branch.timeRange.substringBefore("-")})",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { if (it.length <= 60) birthPlace = it },
                        label = { Text("出生地点（选填）") },
                        placeholder = { Text("例如：北京市、上海市") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 300) notes = it },
                        label = { Text("备注说明（选填）") },
                        placeholder = { Text("记录关心事项或命理备注") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            if (cleanName.isEmpty()) {
                                validationError = "请输入命主姓名或称呼"
                                return@Button
                            }
                            onSave(
                                if (isEditingExisting) initialInput?.profileId else null,
                                cleanName,
                                gender,
                                year.coerceIn(1901, 2099),
                                month.coerceIn(1, 12),
                                safeDay,
                                hour.coerceIn(0, 23),
                                minute.coerceIn(0, 59),
                                birthPlace,
                                notes,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("save_profile_button"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericStepperField(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = {
                        val next = (value - 1).coerceIn(range)
                        onValueChange(next)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "减少$label",
                        modifier = Modifier.height(18.dp),
                    )
                }
                Text(
                    text = if (label == "年") "$value" else value.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = {
                        val next = (value + 1).coerceIn(range)
                        onValueChange(next)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "增加$label",
                        modifier = Modifier.height(18.dp),
                    )
                }
            }
        }
    }
}
