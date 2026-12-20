package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AnnualFortuneForecast
import com.example.data.model.AnalysisRecord
import com.example.data.model.AnalysisType
import com.example.data.model.PricingCatalog
import com.example.engine.BaZiChart
import com.example.engine.ZiWeiChart
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.ActiveBirthInput
import com.example.viewmodel.AiReadingState
import com.example.viewmodel.CloudListState
import com.example.viewmodel.FortuneScoreState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisScreen(
    activeInput: ActiveBirthInput,
    baZiChart: BaZiChart,
    ziWeiChart: ZiWeiChart,
    targetYear: Int,
    selectedAnalysisType: AnalysisType,
    aiReadingState: AiReadingState,
    fortuneScoreState: FortuneScoreState,
    recordsState: CloudListState<AnalysisRecord>,
    pricingCatalog: PricingCatalog,
    isCurrentReadingUnlocked: Boolean,
    isCurrentFortuneUnlocked: Boolean,
    isVipUnlocked: Boolean,
    onChangeTargetYear: (Int) -> Unit,
    onSelectAnalysisType: (AnalysisType) -> Unit,
    onGenerateAnalysis: (AnalysisType, String) -> Unit,
    onGenerateFortuneForecast: () -> Unit,
    onRequestUnlockReading: () -> Unit,
    onRequestUnlockFortune: () -> Unit,
    onSaveReading: () -> Unit,
    onDeleteRecord: (AnalysisRecord) -> Unit,
) {
    val astroColors = LocalAstroColors.current
    var customQuestion by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Atmospheric Hero Context Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_celestial_banner_1797691761174),
                    contentDescription = stringResource(R.string.cd_celestial_banner),
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeInput.name} · 专家解析室",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "八字 ${baZiChart.yearPillar.ganZhi} ${baZiChart.monthPillar.ganZhi} ${baZiChart.dayPillar.ganZhi} ${baZiChart.hourPillar.ganZhi} ｜ 紫微${ziWeiChart.bureau.zhName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (isVipUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = astroColors.huaLu.copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, astroColors.huaLu.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = astroColors.huaLu,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "永久详批已解锁",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = astroColors.huaLu,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "推演目标流年：",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { onChangeTargetYear(targetYear - 1) }) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "上一年",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${targetYear}年 (${ziWeiChart.liuNianStem.zhName}${ziWeiChart.liuNianPalace.branch.zhName})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        IconButton(onClick = { onChangeTargetYear(targetYear + 1) }) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "下一年",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Annual Fortune Structured Scorecard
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${targetYear}年运势精测指数",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    OutlinedButton(
                        onClick = onGenerateFortuneForecast,
                        enabled = fortuneScoreState !is FortuneScoreState.Loading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("predict_fortune_button"),
                    ) {
                        Text(if (fortuneScoreState is FortuneScoreState.Success) "重新测算" else "测算评分")
                    }
                }

                when (fortuneScoreState) {
                    is FortuneScoreState.Idle -> {
                        Text(
                            text = "点击「测算评分」，结合原局八字喜用、大限四化与 ${targetYear} 年流年飞星，生成综合流年总评（免费预览），付费可解锁四维分项指数与吉凶流月精断。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is FortuneScoreState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(
                                text = "正在结合飞星四化与流年干支推演评分…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is FortuneScoreState.Error -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = fortuneScoreState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = onGenerateFortuneForecast) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.action_retry),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }

                    is FortuneScoreState.Success -> {
                        AnnualFortuneContent(
                            forecast = fortuneScoreState.forecast,
                            unlocked = isCurrentFortuneUnlocked,
                            singlePrice = pricingCatalog.singleReadingPriceYuan,
                            onRequestUnlock = onRequestUnlockFortune,
                        )
                    }
                }
            }
        }

        // Section 2: Detailed Master Chart Reading (Free Preview + Paywall Unlock)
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
                        text = "专家解析 · 深度命盘详批",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (!isCurrentReadingUnlocked) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "详批需付费 ¥${pricingCatalog.singleReadingPriceYuan}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalysisType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedAnalysisType == type,
                            onClick = { onSelectAnalysisType(type) },
                            label = { Text(type.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("analysis_type_${type.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = selectedAnalysisType.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = customQuestion,
                    onValueChange = { if (it.length <= 160) customQuestion = it },
                    label = { Text("定向提问（选填）") },
                    placeholder = { Text("例如：今年适合跳槽创业吗？感情走势如何？") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analysis_question_input"),
                )

                Button(
                    onClick = { onGenerateAnalysis(selectedAnalysisType, customQuestion.trim()) },
                    enabled = aiReadingState !is AiReadingState.Loading && aiReadingState !is AiReadingState.Streaming,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_analysis_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("开始专家解析 · ${selectedAnalysisType.title}")
                }

                when (aiReadingState) {
                    is AiReadingState.Idle -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "选择上方专题并点击「开始专家解析」，系统将结合当前八字四柱十神与紫微十二宫飞星四化生成专属报告（免费试读导语，支持支付宝/微信解锁专家全文详批）。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    is AiReadingState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 14.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(
                                text = "正在排演命盘格局与飞星四化脉络…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    is AiReadingState.Streaming -> {
                        val previewText = if (isCurrentReadingUnlocked) {
                            aiReadingState.text
                        } else {
                            aiReadingState.text.take(PREVIEW_CHAR_LIMIT)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(0.8.dp, astroColors.goldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "${aiReadingState.type.title} · 专家解析书写中",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = previewText + if (!isCurrentReadingUnlocked && aiReadingState.text.length >= PREVIEW_CHAR_LIMIT) "…" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!isCurrentReadingUnlocked) {
                                    Text(
                                        text = "完整详细批注生成中，付款后即可立即解锁全文…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    is AiReadingState.Success -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, astroColors.goldAccent.copy(alpha = 0.5f)),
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
                                        text = if (isCurrentReadingUnlocked) {
                                            "${aiReadingState.type.title} · 专家解析全文"
                                        } else {
                                            "${aiReadingState.type.title} · 专家解析试读"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (isCurrentReadingUnlocked) {
                                        OutlinedButton(
                                            onClick = onSaveReading,
                                            enabled = !aiReadingState.savedToLocal,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("save_reading_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (aiReadingState.savedToLocal) {
                                                    Icons.Rounded.BookmarkAdded
                                                } else {
                                                    Icons.Rounded.BookmarkAdd
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (aiReadingState.savedToLocal) "已收藏" else "收藏本机")
                                        }
                                    }
                                }
                                HorizontalDivider(color = astroColors.subtleBorder)

                                if (isCurrentReadingUnlocked) {
                                    Text(
                                        text = aiReadingState.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    val previewExcerpt = remember(aiReadingState.text) {
                                        aiReadingState.text.take(PREVIEW_CHAR_LIMIT)
                                    }
                                    val lockedCharCount = (aiReadingState.text.length - previewExcerpt.length).coerceAtLeast(0)

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "$previewExcerpt……",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(bottom = 18.dp),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.0f to Color.Transparent,
                                                            0.55f to Color.Transparent,
                                                            1.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                                        )
                                                    )
                                                )
                                        )
                                    }

                                    DetailedPaywallBanner(
                                        title = "余下约 ${lockedCharCount} 字专家解析全文已锁定",
                                        subtitle = "包含紫微宫干飞星秘断、八字喜用神调候、事业财运感情详析与趋吉避凶建议。",
                                        buttonLabel = "支付宝 / 微信解锁专家解析（¥${pricingCatalog.singleReadingPriceYuan} 起）",
                                        onUnlockClick = onRequestUnlockReading,
                                        buttonTestTag = "unlock_reading_paywall_button",
                                    )
                                }
                            }
                        }
                    }

                    is AiReadingState.Error -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = aiReadingState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                OutlinedButton(
                                    onClick = { onGenerateAnalysis(selectedAnalysisType, customQuestion.trim()) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Local Saved Readings History
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, astroColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "本机专家解析收藏",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                when (recordsState) {
                    is CloudListState.Loading -> {
                        Text(
                            text = "正在加载本机收藏记录…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is CloudListState.Error -> {
                        Text(
                            text = recordsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    is CloudListState.Success -> {
                        if (recordsState.items.isEmpty()) {
                            Text(
                                text = "尚无收藏报告。解锁并生成专家解析后，点击「收藏本机」即可随时离线回顾。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            recordsState.items.forEach { record ->
                                SavedAnalysisRecordCard(
                                    record = record,
                                    onDelete = { onDeleteRecord(record) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedPaywallBanner(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onUnlockClick: () -> Unit,
    buttonTestTag: String,
) {
    val astroColors = LocalAstroColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, astroColors.goldAccent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onUnlockClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag(buttonTestTag),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(buttonLabel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnnualFortuneContent(
    forecast: AnnualFortuneForecast,
    unlocked: Boolean,
    singlePrice: String,
    onRequestUnlock: () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Free Overall Score & Headline Preview
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(86.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = astroColors.subtleBorder,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = astroColors.goldAccent,
                        startAngle = -90f,
                        sweepAngle = 360f * (forecast.overallScore / 100f),
                        useCenter = false,
                        style = stroke,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${forecast.overallScore}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "综合运势",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = forecast.headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (unlocked && forecast.siHuaInsight.isNotBlank()) {
                    Text(
                        text = forecast.siHuaInsight,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (!unlocked) {
                    Text(
                        text = "四维分项评分、流年四化详解、吉凶流月与行动建议需解锁后查看。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (!unlocked) {
            DetailedPaywallBanner(
                title = "解锁流年四维详解与吉凶流月",
                subtitle = "查看事业、财运、感情、健康精准评分，以及全年吉月、慎行月与流年趋避指南。",
                buttonLabel = "微信 / 支付宝解锁流年精测（¥$singlePrice 起）",
                onUnlockClick = onRequestUnlock,
                buttonTestTag = "unlock_fortune_paywall_button",
            )
            return
        }

        // Unlocked 4 Dimension Score Bars
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DimensionBar("事业学业", forecast.careerScore, astroColors.huaQuan)
            DimensionBar("财运理财", forecast.wealthScore, astroColors.huaLu)
            DimensionBar("感情人际", forecast.loveScore, astroColors.huaKe)
            DimensionBar("身心健康", forecast.healthScore, astroColors.wood)
        }

        if (forecast.luckyMonths.isNotEmpty() || forecast.cautionMonths.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                forecast.luckyMonths.forEach { m ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = astroColors.huaLu.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "吉月 · $m",
                            style = MaterialTheme.typography.labelSmall,
                            color = astroColors.huaLu,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                forecast.cautionMonths.forEach { m ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = astroColors.huaJi.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "慎行 · $m",
                            style = MaterialTheme.typography.labelSmall,
                            color = astroColors.huaJi,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        if (forecast.actionTips.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "流年趋避建议",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                forecast.actionTips.forEachIndexed { i, tip ->
                    Text(
                        text = "${i + 1}. $tip",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun DimensionBar(label: String, score: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(60.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0.05f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
        Text(
            text = "${score}分",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.width(38.dp),
        )
    }
}

@Composable
private fun SavedAnalysisRecordCard(
    record: AnalysisRecord,
    onDelete: () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(0.7.dp, astroColors.subtleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${record.profileName} · ${record.resolvedAnalysisType().title} (${record.targetYear}年)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = record.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                    )
                }
                Row {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "收起" else "展开详情",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除记录",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (expanded) {
                HorizontalDivider(
                    color = astroColors.subtleBorder,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Text(
                    text = record.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private const val PREVIEW_CHAR_LIMIT = 160
