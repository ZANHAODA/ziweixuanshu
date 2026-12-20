package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BaZiChart
import com.example.engine.BaZiPillar
import com.example.engine.DaYunPillar
import com.example.engine.FiveElement
import com.example.ui.theme.AstroColorPalette
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.ActiveBirthInput

@Composable
fun BaZiChartScreen(
    activeInput: ActiveBirthInput,
    baZiChart: BaZiChart,
    targetYear: Int,
    onChangeTargetYear: (Int) -> Unit,
    onOpenQuickEdit: () -> Unit,
    onNavigateToBaZiAnalysis: () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    val liuNian = remember(baZiChart, targetYear, activeInput.year) {
        baZiChart.liuNianFor(targetYear, activeInput.year)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Header Strip
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = activeInput.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${activeInput.gender.label} · 属${baZiChart.zodiac}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "公历 ${activeInput.year}年${activeInput.month}月${activeInput.day}日 ${activeInput.hour.toString().padStart(2, '0')}:${activeInput.minute.toString().padStart(2, '0')} ｜ ${baZiChart.patternTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onOpenQuickEdit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bazi_edit_birth_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("重选生辰")
                }
            }
        }

        // Four Pillars Matrix Card (四柱排盘核心表)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bazi_four_pillars_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "四柱命盘",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "日主 ${baZiChart.dayMaster.zhName}${baZiChart.dayMaster.element.zhName} (${baZiChart.dayMasterStrength})",
                        style = MaterialTheme.typography.labelLarge,
                        color = astroColors.colorForElement(baZiChart.dayMaster.element),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    baZiChart.pillars.forEachIndexed { idx, pillar ->
                        PillarColumnCard(
                            pillar = pillar,
                            isDayPillar = idx == 2,
                            astroColors = astroColors,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Five Elements Balance & YongShen Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "五行旺衰与喜用神",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${baZiChart.dayMasterStrength} · ${baZiChart.strengthScore}分",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiveElement.entries.forEach { element ->
                        val pct = baZiChart.elementScores[element] ?: 0f
                        val elColor = astroColors.colorForElement(element)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = element.zhName,
                                style = MaterialTheme.typography.titleMedium,
                                color = elColor,
                                modifier = Modifier.width(24.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(elColor)
                                )
                            }
                            Text(
                                text = "${"%.0f".format(pct)}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(38.dp),
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                }

                HorizontalDivider(color = astroColors.subtleBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ElementTagGroup(
                        title = "喜用五行",
                        elements = baZiChart.favorableElements,
                        astroColors = astroColors,
                        modifier = Modifier.weight(1f),
                    )
                    ElementTagGroup(
                        title = "忌神参考",
                        elements = baZiChart.unfavorableElements,
                        astroColors = astroColors,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Da Yun & Liu Nian Timeline Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "十年大运与流年",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${baZiChart.startDaYunAge}岁起运",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Da Yun Horizontal Scroll Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    baZiChart.daYunList.forEach { dy ->
                        val isActive = liuNian.nominalAge in dy.startAge..(dy.startAge + 9)
                        DaYunCard(
                            daYun = dy,
                            isActive = isActive,
                            astroColors = astroColors,
                        )
                    }
                }

                HorizontalDivider(color = astroColors.subtleBorder)

                // Target Year Quick Chips
                Text(
                    text = "流年干支推演（当前选定 ${targetYear}年 · 虚岁${liuNian.nominalAge}岁）",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (2024..2031).forEach { yr ->
                        FilterChip(
                            selected = yr == targetYear,
                            onClick = { onChangeTargetYear(yr) },
                            label = { Text("${yr}年") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(0.8.dp, astroColors.goldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = liuNian.ganZhi,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "天干${liuNian.stemTenGod.zhName} · 地支${liuNian.branchMainTenGod.zhName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "纳音：${liuNian.naYin} ｜ 虚岁 ${liuNian.nominalAge} 岁",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onNavigateToBaZiAnalysis,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bazi_ai_analysis_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("专家解析八字喜用与 ${targetYear} 流年运势")
                }
            }
        }
    }
}

@Composable
private fun PillarColumnCard(
    pillar: BaZiPillar,
    isDayPillar: Boolean,
    astroColors: AstroColorPalette,
    modifier: Modifier = Modifier,
) {
    val bg = if (isDayPillar) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val border = if (isDayPillar) astroColors.goldAccent else astroColors.subtleBorder

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(bg)
            .border(if (isDayPillar) 1.2.dp else 0.7.dp, border, MaterialTheme.shapes.medium)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = pillar.title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isDayPillar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        ) {
            Text(
                text = pillar.stemTenGod,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDayPillar) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        // Giant Stem & Branch
        Text(
            text = pillar.stem.zhName,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
            color = astroColors.colorForElement(pillar.stem.element),
        )
        Text(
            text = pillar.branch.zhName,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
            color = astroColors.colorForElement(pillar.branch.element),
        )

        HorizontalDivider(
            color = astroColors.subtleBorder,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        // Hidden Stems + Ten Gods
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            pillar.hiddenStemDetails.forEach { (hStem, hTenGod) ->
                Text(
                    text = "${hStem.zhName}·${hTenGod.shortName}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = astroColors.colorForElement(hStem.element).copy(alpha = 0.9f),
                )
            }
        }

        HorizontalDivider(
            color = astroColors.subtleBorder,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Text(
            text = pillar.naYin,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = "${pillar.lifeStage} · 空${pillar.kongWang}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ElementTagGroup(
    title: String,
    elements: List<FiveElement>,
    astroColors: AstroColorPalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            elements.forEach { el ->
                val c = astroColors.colorForElement(el)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = c.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, c.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = el.zhName,
                        style = MaterialTheme.typography.labelLarge,
                        color = c,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DaYunCard(
    daYun: DaYunPillar,
    isActive: Boolean,
    astroColors: AstroColorPalette,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = if (isActive) 1.4.dp else 0.7.dp,
            color = if (isActive) astroColors.goldAccent else astroColors.subtleBorder,
        ),
        modifier = Modifier.width(74.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "${daYun.startYear}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = daYun.ageRange,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = daYun.stem.zhName,
                style = MaterialTheme.typography.titleLarge,
                color = astroColors.colorForElement(daYun.stem.element),
            )
            Text(
                text = daYun.branch.zhName,
                style = MaterialTheme.typography.titleLarge,
                color = astroColors.colorForElement(daYun.branch.element),
            )
            Text(
                text = "${daYun.stemTenGod.shortName}/${daYun.branchMainTenGod.shortName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = daYun.naYin,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

fun AstroColorPalette.colorForElement(element: FiveElement): Color = when (element) {
    FiveElement.WOOD -> wood
    FiveElement.FIRE -> fire
    FiveElement.EARTH -> earth
    FiveElement.METAL -> metal
    FiveElement.WATER -> water
}
