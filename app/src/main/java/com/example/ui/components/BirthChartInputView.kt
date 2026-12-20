package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BirthProfile
import com.example.data.model.Gender
import com.example.engine.EarthlyBranch
import com.example.engine.LunarCalendarConverter
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.ActiveBirthInput

private enum class BirthFieldPicker {
    YEAR,
    MONTH,
    DAY,
    HOUR,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BirthChartInputView(
    chartTitle: String,
    chartSubtitle: String,
    submitButtonLabel: String,
    initialInput: ActiveBirthInput,
    savedProfiles: List<BirthProfile>,
    onSelectSavedProfile: (BirthProfile) -> Unit,
    onSubmitBirthData: (
        name: String,
        gender: Gender,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        saveToProfiles: Boolean,
    ) -> Unit,
) {
    val astroColors = LocalAstroColors.current

    var name by remember(initialInput.profileId) {
        mutableStateOf(if (initialInput.name == "默认命例") "" else initialInput.name)
    }
    var gender by remember(initialInput.profileId) { mutableStateOf(initialInput.gender) }
    var year by remember(initialInput.profileId) { mutableIntStateOf(initialInput.year) }
    var month by remember(initialInput.profileId) { mutableIntStateOf(initialInput.month) }
    var day by remember(initialInput.profileId) { mutableIntStateOf(initialInput.day) }
    var hour by remember(initialInput.profileId) { mutableIntStateOf(initialInput.hour) }
    var saveToProfiles by remember { mutableStateOf(true) }
    var activePicker by remember { mutableStateOf<BirthFieldPicker?>(null) }

    val maxDay = LunarCalendarConverter.maxDaysInMonth(year, month)
    val safeDay = day.coerceIn(1, maxDay)
    val lunarPreview = remember(year, month, safeDay, hour) {
        LunarCalendarConverter.solarToLunar(year, month, safeDay, hour)
    }
    val shichen = remember(hour) { EarthlyBranch.fromHour(hour) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Atmospheric Hero Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_celestial_banner_1797691761174),
                    contentDescription = stringResource(R.string.cd_celestial_banner),
                    contentScale = ContentScale.Crop,
                    alpha = 0.38f,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = chartTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = chartSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Saved Profiles Quick Load Strip (if user already saved profiles)
        if (savedProfiles.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, astroColors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "快捷载入已存命例",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        savedProfiles.take(8).forEach { profile ->
                            FilterChip(
                                selected = false,
                                onClick = { onSelectSavedProfile(profile) },
                                label = {
                                    Text("${profile.name} (${profile.birthYear}-${profile.birthMonth}-${profile.birthDay})")
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        }

        // Main Birth Year / Month / Day / Hour Form Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "第一步：选择出生年月日时（公历）",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Optional Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text("命主姓名 / 称呼（选填）") },
                    placeholder = { Text("留空将默认记为「本人命盘」") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("birth_input_name"),
                )

                // Gender Selector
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
                                .testTag("birth_input_gender_${option.name.lowercase()}"),
                        )
                    }
                }

                // 2x2 Grid for Year, Month, Day, Hour selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PickerSelectorTile(
                        label = "出生年份",
                        valueText = "${year}年",
                        subText = "${lunarPreview.yearStem.zhName}${lunarPreview.yearBranch.zhName}年",
                        onClick = { activePicker = BirthFieldPicker.YEAR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("birth_picker_year"),
                    )
                    PickerSelectorTile(
                        label = "出生月份",
                        valueText = "${month}月",
                        subText = "公历月份",
                        onClick = { activePicker = BirthFieldPicker.MONTH },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("birth_picker_month"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PickerSelectorTile(
                        label = "出生日期",
                        valueText = "${safeDay}日",
                        subText = "本月共${maxDay}天",
                        onClick = { activePicker = BirthFieldPicker.DAY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("birth_picker_day"),
                    )
                    PickerSelectorTile(
                        label = "出生时辰",
                        valueText = "${hour.toString().padStart(2, '0')}时 · ${shichen.shichenLabel}",
                        subText = shichen.timeRange,
                        onClick = { activePicker = BirthFieldPicker.HOUR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("birth_picker_hour"),
                    )
                }

                // Live Lunar Conversion Preview Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(0.8.dp, astroColors.goldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "已选公历：${year}年${month}月${safeDay}日 ${hour.toString().padStart(2, '0')}:00（${shichen.shichenLabel}）",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "对应农历：${lunarPreview.fullLunarLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Save to local profiles checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { saveToProfiles = !saveToProfiles },
                ) {
                    Checkbox(
                        checked = saveToProfiles,
                        onCheckedChange = { saveToProfiles = it },
                    )
                    Text(
                        text = "排盘后自动保存至本机命例档案，方便下次查看",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Primary Submit Button
                Button(
                    onClick = {
                        onSubmitBirthData(
                            name.trim().ifBlank { "本人命盘" },
                            gender,
                            year,
                            month,
                            safeDay,
                            hour,
                            0,
                            saveToProfiles,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_chart_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = submitButtonLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }

    // Modal Pickers for Year / Month / Day / Hour
    when (activePicker) {
        BirthFieldPicker.YEAR -> YearPickerDialog(
            selectedYear = year,
            onDismiss = { activePicker = null },
            onSelectYear = { picked ->
                year = picked
                day = day.coerceIn(1, LunarCalendarConverter.maxDaysInMonth(picked, month))
                activePicker = null
            },
        )

        BirthFieldPicker.MONTH -> MonthPickerDialog(
            selectedMonth = month,
            onDismiss = { activePicker = null },
            onSelectMonth = { picked ->
                month = picked
                day = day.coerceIn(1, LunarCalendarConverter.maxDaysInMonth(year, picked))
                activePicker = null
            },
        )

        BirthFieldPicker.DAY -> DayPickerDialog(
            maxDay = maxDay,
            selectedDay = safeDay,
            onDismiss = { activePicker = null },
            onSelectDay = { picked ->
                day = picked
                activePicker = null
            },
        )

        BirthFieldPicker.HOUR -> HourPickerDialog(
            selectedHour = hour,
            onDismiss = { activePicker = null },
            onSelectHour = { picked ->
                hour = picked
                activePicker = null
            },
        )

        null -> Unit
    }
}

@Composable
private fun PickerSelectorTile(
    label: String,
    valueText: String,
    subText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val astroColors = LocalAstroColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, astroColors.cardBorder),
        modifier = modifier
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "选择$label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun YearPickerDialog(
    selectedYear: Int,
    onDismiss: () -> Unit,
    onSelectYear: (Int) -> Unit,
) {
    val decades = remember {
        listOf(
            "1940-59" to (1940..1959).toList(),
            "1960-69" to (1960..1969).toList(),
            "1970-79" to (1970..1979).toList(),
            "1980-89" to (1980..1989).toList(),
            "1990-99" to (1990..1999).toList(),
            "2000-09" to (2000..2009).toList(),
            "2010-19" to (2010..2019).toList(),
            "2020-35" to (2020..2035).toList(),
        )
    }
    var selectedDecadeIndex by remember {
        mutableIntStateOf(
            decades.indexOfFirst { selectedYear in it.second }.takeIf { it >= 0 } ?: 4
        )
    }

    PickerDialogFrame(title = "选择出生年份（公历）", onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            decades.forEachIndexed { idx, (label, _) ->
                FilterChip(
                    selected = idx == selectedDecadeIndex,
                    onClick = { selectedDecadeIndex = idx },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val years = decades[selectedDecadeIndex].second
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp),
        ) {
            items(years) { yr ->
                PickerGridCell(
                    label = "${yr}年",
                    selected = yr == selectedYear,
                    onClick = { onSelectYear(yr) },
                )
            }
        }
    }
}

@Composable
private fun MonthPickerDialog(
    selectedMonth: Int,
    onDismiss: () -> Unit,
    onSelectMonth: (Int) -> Unit,
) {
    PickerDialogFrame(title = "选择出生月份（公历）", onDismiss = onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
        ) {
            items((1..12).toList()) { m ->
                PickerGridCell(
                    label = "${m}月",
                    selected = m == selectedMonth,
                    onClick = { onSelectMonth(m) },
                )
            }
        }
    }
}

@Composable
private fun DayPickerDialog(
    maxDay: Int,
    selectedDay: Int,
    onDismiss: () -> Unit,
    onSelectDay: (Int) -> Unit,
) {
    PickerDialogFrame(title = "选择出生日期（公历）", onDismiss = onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
        ) {
            items((1..maxDay).toList()) { d ->
                PickerGridCell(
                    label = "${d}日",
                    selected = d == selectedDay,
                    onClick = { onSelectDay(d) },
                )
            }
        }
    }
}

@Composable
private fun HourPickerDialog(
    selectedHour: Int,
    onDismiss: () -> Unit,
    onSelectHour: (Int) -> Unit,
) {
    PickerDialogFrame(title = "选择出生时辰（24小时制）", onDismiss = onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
        ) {
            items((0..23).toList()) { h ->
                val branch = EarthlyBranch.fromHour(h)
                PickerGridCell(
                    label = "${h.toString().padStart(2, '0')}时 · ${branch.shichenLabel}",
                    selected = h == selectedHour,
                    onClick = { onSelectHour(h) },
                )
            }
        }
    }
}

@Composable
private fun PickerDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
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
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun PickerGridCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.7.dp,
            color = if (selected) astroColors.goldAccent else astroColors.subtleBorder,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}
