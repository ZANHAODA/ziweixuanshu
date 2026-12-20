package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FlyingSiHuaArrow
import com.example.engine.SiHuaType
import com.example.engine.StarCategory
import com.example.engine.StarPlacement
import com.example.engine.ZiWeiChart
import com.example.engine.ZiWeiPalace
import com.example.ui.theme.AstroColorPalette
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.ActiveBirthInput
import com.example.viewmodel.FlyDisplayMode
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// Traditional 4x4 grid coordinates (col, row) for each EarthlyBranch index (0=子..11=亥)
private val BRANCH_GRID_POSITIONS: Map<Int, Pair<Int, Int>> = mapOf(
    5 to (0 to 0),  // 巳
    6 to (1 to 0),  // 午
    7 to (2 to 0),  // 未
    8 to (3 to 0),  // 申
    4 to (0 to 1),  // 辰
    9 to (3 to 1),  // 酉
    3 to (0 to 2),  // 卯
    10 to (3 to 2), // 戌
    2 to (0 to 3),  // 寅
    1 to (1 to 3),  // 丑
    0 to (2 to 3),  // 子
    11 to (3 to 3), // 亥
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZiWeiChartScreen(
    activeInput: ActiveBirthInput,
    ziWeiChart: ZiWeiChart,
    selectedPalaceBranch: Int?,
    flyDisplayMode: FlyDisplayMode,
    showSanFangLines: Boolean,
    targetYear: Int,
    onSelectPalace: (Int) -> Unit,
    onSelectFlyMode: (FlyDisplayMode) -> Unit,
    onToggleSanFang: () -> Unit,
    onChangeTargetYear: (Int) -> Unit,
    onOpenQuickEdit: () -> Unit,
    onNavigateToSiHuaAnalysis: () -> Unit,
) {
    val astroColors = LocalAstroColors.current
    val effectiveSourceBranch = when (flyDisplayMode) {
        FlyDisplayMode.PALACE_FLY -> selectedPalaceBranch ?: ziWeiChart.mingBranchIndex
        FlyDisplayMode.DAXIAN_SIHUA -> ziWeiChart.activeDaXianBranchIndex
        FlyDisplayMode.LIUNIAN_SIHUA -> ziWeiChart.liuNianBranchIndex
        FlyDisplayMode.BIRTH_SIHUA -> selectedPalaceBranch ?: ziWeiChart.mingBranchIndex
    }

    val activePalace = ziWeiChart.palaceAt(effectiveSourceBranch)
    val sanFangSet = remember(effectiveSourceBranch) { ziWeiChart.sanFangSiZheng(effectiveSourceBranch) }

    // Determine flying arrows to display based on current mode
    val displayedArrows: List<FlyingSiHuaArrow> = remember(ziWeiChart, effectiveSourceBranch, flyDisplayMode) {
        when (flyDisplayMode) {
            FlyDisplayMode.PALACE_FLY -> ziWeiChart.flyingArrowsFrom(effectiveSourceBranch)
            FlyDisplayMode.DAXIAN_SIHUA -> ziWeiChart.flyingArrowsFrom(ziWeiChart.activeDaXianBranchIndex)
            FlyDisplayMode.LIUNIAN_SIHUA -> {
                val lnStem = ziWeiChart.liuNianStem
                val lnPalace = ziWeiChart.liuNianPalace
                SiHuaType.entries.mapNotNull { type ->
                    val starName = lnStem.siHuaMap()[type] ?: return@mapNotNull null
                    val targetPalace = ziWeiChart.palacesByBranch.values.firstOrNull { p ->
                        p.stars.any { it.name == starName }
                    } ?: return@mapNotNull null
                    FlyingSiHuaArrow(
                        sourceBranchIndex = lnPalace.branchIndex,
                        sourcePalaceName = "流年命宫(${lnPalace.branch.zhName})",
                        sourceStem = lnStem,
                        siHuaType = type,
                        starName = starName,
                        targetBranchIndex = targetPalace.branchIndex,
                        targetPalaceName = targetPalace.palaceName.zhName,
                        isSelfOut = targetPalace.branchIndex == lnPalace.branchIndex,
                        isOppositeHit = targetPalace.branchIndex == (lnPalace.branchIndex + 6) % 12,
                    )
                }
            }
            FlyDisplayMode.BIRTH_SIHUA -> emptyList()
        }
    }

    val incomingByBranch: Map<Int, List<FlyingSiHuaArrow>> = remember(displayedArrows) {
        displayedArrows.groupBy { it.targetBranchIndex }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Active Birth Summary Strip + Reselect Birth Date/Time Button
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.9.dp, astroColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeInput.name} · ${activeInput.gender.label}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "公历 ${activeInput.year}年${activeInput.month}月${activeInput.day}日 ${activeInput.hour.toString().padStart(2, '0')}时 ｜ ${ziWeiChart.lunarDate.fullLunarLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenQuickEdit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ziwei_reselect_birth_button"),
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

        // Mode & Legend Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlyDisplayMode.entries.forEach { mode ->
                val isSelected = flyDisplayMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFlyMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fly_mode_${mode.name.lowercase()}"),
                )
            }
            FilterChip(
                selected = showSanFangLines,
                onClick = onToggleSanFang,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Hub,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("三方四正", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("toggle_sanfang_chip"),
            )
        }

        // SiHua Color Legend Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SiHuaType.entries.forEach { siHua ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(astroColors.colorForSiHua(siHua))
                        )
                        Text(
                            text = siHua.zhName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text(
                text = "点击任意宫位飞星",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // Authentic 4x4 Traditional Zi Wei Grid with Flying Star Canvas Overlay
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ziwei_chart_grid")
        ) {
            val gridWidth = maxWidth.coerceAtMost(640.dp)
            val cellHeight = (gridWidth / 4f * 1.24f).coerceIn(106.dp, 154.dp)
            val totalHeight = cellHeight * 4

            Box(
                modifier = Modifier
                    .width(gridWidth)
                    .height(totalHeight)
                    .align(Alignment.Center)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, astroColors.goldAccent.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
            ) {
                // 4x4 Palace Grid
                Column(modifier = Modifier.fillMaxSize()) {
                    // Row 0: 巳(5), 午(6), 未(7), 申(8)
                    Row(modifier = Modifier.fillMaxWidth().height(cellHeight)) {
                        listOf(5, 6, 7, 8).forEach { bIdx ->
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(bIdx),
                                isSelectedSource = bIdx == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && bIdx in sanFangSet,
                                isActiveDaXian = bIdx == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = bIdx == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[bIdx].orEmpty(),
                                onClick = { onSelectPalace(bIdx) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }

                    // Middle 2 rows: Left(辰4, 卯3) + Center(2x2 Info Panel) + Right(酉9, 戌10)
                    Row(modifier = Modifier.fillMaxWidth().height(cellHeight * 2)) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(4),
                                isSelectedSource = 4 == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && 4 in sanFangSet,
                                isActiveDaXian = 4 == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = 4 == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[4].orEmpty(),
                                onClick = { onSelectPalace(4) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(3),
                                isSelectedSource = 3 == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && 3 in sanFangSet,
                                isActiveDaXian = 3 == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = 3 == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[3].orEmpty(),
                                onClick = { onSelectPalace(3) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }

                        // Center 2x2 Courtyard (中宫)
                        CenterPalacePanel(
                            activeInput = activeInput,
                            ziWeiChart = ziWeiChart,
                            targetYear = targetYear,
                            onChangeTargetYear = onChangeTargetYear,
                            onOpenQuickEdit = onOpenQuickEdit,
                            modifier = Modifier.weight(2f).fillMaxHeight(),
                        )

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(9),
                                isSelectedSource = 9 == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && 9 in sanFangSet,
                                isActiveDaXian = 9 == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = 9 == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[9].orEmpty(),
                                onClick = { onSelectPalace(9) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(10),
                                isSelectedSource = 10 == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && 10 in sanFangSet,
                                isActiveDaXian = 10 == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = 10 == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[10].orEmpty(),
                                onClick = { onSelectPalace(10) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }

                    // Row 3: 寅(2), 丑(1), 子(0), 亥(11)
                    Row(modifier = Modifier.fillMaxWidth().height(cellHeight)) {
                        listOf(2, 1, 0, 11).forEach { bIdx ->
                            PalaceCell(
                                palace = ziWeiChart.palaceAt(bIdx),
                                isSelectedSource = bIdx == effectiveSourceBranch,
                                isInSanFang = showSanFangLines && bIdx in sanFangSet,
                                isActiveDaXian = bIdx == ziWeiChart.activeDaXianBranchIndex,
                                isLiuNian = bIdx == ziWeiChart.liuNianBranchIndex,
                                incomingArrows = incomingByBranch[bIdx].orEmpty(),
                                onClick = { onSelectPalace(bIdx) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }

                // Flying Star Four Transformations & San Fang Si Zheng Canvas Overlay
                FlyingStarOverlayCanvas(
                    sourceBranchIndex = effectiveSourceBranch,
                    sanFangBranches = sanFangSet,
                    showSanFangLines = showSanFangLines,
                    flyingArrows = displayedArrows,
                    astroColors = astroColors,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Flying Star Four Transformations Inspector Card
        FlyingStarInspectorCard(
            activePalace = activePalace,
            flyDisplayMode = flyDisplayMode,
            ziWeiChart = ziWeiChart,
            displayedArrows = displayedArrows,
            onNavigateToSiHuaAnalysis = onNavigateToSiHuaAnalysis,
        )
    }
}

@Composable
private fun PalaceCell(
    palace: ZiWeiPalace,
    isSelectedSource: Boolean,
    isInSanFang: Boolean,
    isActiveDaXian: Boolean,
    isLiuNian: Boolean,
    incomingArrows: List<FlyingSiHuaArrow>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val astroColors = LocalAstroColors.current
    val bgColor = when {
        isSelectedSource -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
        incomingArrows.isNotEmpty() -> astroColors.colorForSiHua(incomingArrows.first().siHuaType).copy(alpha = 0.12f)
        isInSanFang -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isSelectedSource -> astroColors.goldAccent
        incomingArrows.isNotEmpty() -> astroColors.colorForSiHua(incomingArrows.first().siHuaType).copy(alpha = 0.75f)
        isInSanFang -> astroColors.goldAccent.copy(alpha = 0.35f)
        else -> astroColors.subtleBorder
    }

    Box(
        modifier = modifier
            .background(bgColor)
            .border(if (isSelectedSource) 1.5.dp else 0.6.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("palace_cell_${palace.branch.ordinal}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top section: Main & Auxiliary stars
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                val mainStars = palace.mainStars
                if (mainStars.isEmpty()) {
                    Text(
                        text = "空宫",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                } else {
                    mainStars.forEach { star ->
                        StarLineRow(star = star, astroColors = astroColors, isMain = true)
                    }
                }

                // Compact Aux Stars (up to 4 most salient)
                val visibleAux = palace.auxStars.take(4)
                if (visibleAux.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    visibleAux.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            pair.forEach { aux ->
                                val auxColor = when (aux.category) {
                                    StarCategory.AUSPICIOUS -> astroColors.auspiciousStar
                                    StarCategory.MALEFIC -> astroColors.maleficStar
                                    else -> astroColors.minorStar
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = aux.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                                        color = auxColor,
                                        maxLines = 1,
                                    )
                                    if (aux.birthSiHua != null) {
                                        SiHuaMiniDot(aux.birthSiHua, astroColors)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom section: Incoming Fly Badges + Palace Name + Stem/Branch + DaXian
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (incomingArrows.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        incomingArrows.forEach { arrow ->
                            val c = astroColors.colorForSiHua(arrow.siHuaType)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(c.copy(alpha = 0.25f))
                                    .border(0.5.dp, c, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = if (arrow.isSelfOut) "自${arrow.siHuaType.shortLabel}" else "飞${arrow.siHuaType.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = c,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = palace.palaceName.zhName.removeSuffix("宫"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isSelectedSource) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            if (palace.isBodyPalace) {
                                Text(
                                    text = "身",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            if (isActiveDaXian) {
                                Text(
                                    text = "限",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (isLiuNian) {
                                Text(
                                    text = "年",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = astroColors.huaKe,
                                )
                            }
                        }
                        Text(
                            text = palace.daXianRange,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = palace.stemBranchLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = astroColors.goldAccent.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StarLineRow(
    star: StarPlacement,
    astroColors: AstroColorPalette,
    isMain: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = star.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (isMain) 11.sp else 9.sp,
                lineHeight = 13.sp,
                fontWeight = if (isMain) FontWeight.Bold else FontWeight.Normal,
            ),
            color = astroColors.mainStar,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        if (star.brightness.isNotEmpty()) {
            Text(
                text = star.brightness,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (star.birthSiHua != null) {
            SiHuaMiniDot(star.birthSiHua, astroColors)
        }
        if (star.selfOutSiHua != null) {
            Text(
                text = "↑${star.selfOutSiHua.shortLabel}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = astroColors.colorForSiHua(star.selfOutSiHua),
            )
        }
    }
}

@Composable
private fun SiHuaMiniDot(type: SiHuaType, astroColors: AstroColorPalette) {
    val c = astroColors.colorForSiHua(type)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(c)
            .padding(horizontal = 2.5.dp, vertical = 0.dp)
    ) {
        Text(
            text = type.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.background,
        )
    }
}

@Composable
private fun CenterPalacePanel(
    activeInput: ActiveBirthInput,
    ziWeiChart: ZiWeiChart,
    targetYear: Int,
    onChangeTargetYear: (Int) -> Unit,
    onOpenQuickEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val astroColors = LocalAstroColors.current
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
            .border(0.6.dp, astroColors.goldAccent.copy(alpha = 0.3f))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = activeInput.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onOpenQuickEdit,
                    modifier = Modifier.testTag("center_edit_birth_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = "修改生辰",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = "${activeInput.gender.label} · ${ziWeiChart.bureau.zhName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = ziWeiChart.lunarDate.fullLunarLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "命主:${ziWeiChart.mingZhu}  身主:${ziWeiChart.shenZhu}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Birth Year SiHua Compact Pills
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "生年四化(${ziWeiChart.lunarDate.yearStem.zhName})",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = astroColors.goldAccent,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ziWeiChart.birthSiHuaSummary.forEach { (type, starName) ->
                    val c = astroColors.colorForSiHua(type)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = starName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = type.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = c,
                        )
                    }
                }
            }
        }

        // Target Liu Nian Stepper
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(
                onClick = { onChangeTargetYear(targetYear - 1) },
                modifier = Modifier.testTag("ziwei_prev_year"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "上一年",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${targetYear}流年",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${ziWeiChart.liuNianStem.zhName}${ziWeiChart.liuNianPalace.branch.zhName} · ${ziWeiChart.currentNominalAge}岁",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onChangeTargetYear(targetYear + 1) },
                modifier = Modifier.testTag("ziwei_next_year"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "下一年",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun FlyingStarOverlayCanvas(
    sourceBranchIndex: Int,
    sanFangBranches: Set<Int>,
    showSanFangLines: Boolean,
    flyingArrows: List<FlyingSiHuaArrow>,
    astroColors: AstroColorPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cellW = size.width / 4f
        val cellH = size.height / 4f

        fun innerAnchor(branchIdx: Int): Offset {
            val (col, row) = BRANCH_GRID_POSITIONS[branchIdx] ?: (0 to 0)
            val cx = (col + 0.5f) * cellW
            val cy = (row + 0.5f) * cellH
            val center = Offset(size.width / 2f, size.height / 2f)
            // Pull anchor slightly inward toward the central courtyard so lines stay legible
            val dx = center.x - cx
            val dy = center.y - cy
            return Offset(cx + dx * 0.24f, cy + dy * 0.24f)
        }

        val sourcePos = innerAnchor(sourceBranchIndex)

        // 1. Subtle dashed San Fang Si Zheng triad/opposition geometry
        if (showSanFangLines) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            sanFangBranches.filter { it != sourceBranchIndex }.forEach { targetIdx ->
                val targetPos = innerAnchor(targetIdx)
                drawLine(
                    color = astroColors.goldAccent.copy(alpha = 0.28f),
                    start = sourcePos,
                    end = targetPos,
                    strokeWidth = 2.2f,
                    pathEffect = dashEffect,
                )
            }
        }

        // 2. Curved Bézier Flying Star Four Transformations Arrows
        val gridCenter = Offset(size.width / 2f, size.height / 2f)
        flyingArrows.forEachIndexed { idx, arrow ->
            val color = astroColors.colorForSiHua(arrow.siHuaType)
            if (arrow.isSelfOut) {
                // Draw glowing ring around self-transforming palace anchor
                drawCircle(
                    color = color.copy(alpha = 0.7f),
                    radius = 16f + idx * 3f,
                    center = sourcePos,
                    style = Stroke(width = 3f),
                )
            } else {
                val targetPos = innerAnchor(arrow.targetBranchIndex)
                val mid = Offset((sourcePos.x + targetPos.x) / 2f, (sourcePos.y + targetPos.y) / 2f)
                // Bend curve slightly differently per SiHua index so overlapping arrows separate visually
                val bendSign = if (idx % 2 == 0) 1f else -1f
                val bendMag = 22f + idx * 10f
                val dx = targetPos.x - sourcePos.x
                val dy = targetPos.y - sourcePos.y
                val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                val perpX = -dy / len
                val perpY = dx / len
                val control = Offset(
                    x = (mid.x + gridCenter.x) * 0.5f + perpX * bendSign * bendMag * 0.45f,
                    y = (mid.y + gridCenter.y) * 0.5f + perpY * bendSign * bendMag * 0.45f,
                )

                val path = Path().apply {
                    moveTo(sourcePos.x, sourcePos.y)
                    quadraticTo(control.x, control.y, targetPos.x, targetPos.y)
                }
                drawPath(
                    path = path,
                    color = color.copy(alpha = 0.78f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round),
                )

                // Arrowhead tangent from control -> targetPos
                val angle = atan2(targetPos.y - control.y, targetPos.x - control.x)
                val headLen = 14f
                val wing1 = Offset(
                    targetPos.x - headLen * cos(angle - 0.48f),
                    targetPos.y - headLen * sin(angle - 0.48f),
                )
                val wing2 = Offset(
                    targetPos.x - headLen * cos(angle + 0.48f),
                    targetPos.y - headLen * sin(angle + 0.48f),
                )
                drawLine(color = color, start = targetPos, end = wing1, strokeWidth = 3.2f, cap = StrokeCap.Round)
                drawLine(color = color, start = targetPos, end = wing2, strokeWidth = 3.2f, cap = StrokeCap.Round)
                drawCircle(color = color, radius = 4.5f, center = sourcePos)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlyingStarInspectorCard(
    activePalace: ZiWeiPalace,
    flyDisplayMode: FlyDisplayMode,
    ziWeiChart: ZiWeiChart,
    displayedArrows: List<FlyingSiHuaArrow>,
    onNavigateToSiHuaAnalysis: () -> Unit,
) {
    val astroColors = LocalAstroColors.current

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
                Column {
                    Text(
                        text = when (flyDisplayMode) {
                            FlyDisplayMode.PALACE_FLY -> "${activePalace.palaceName.zhName} [${activePalace.stemBranchLabel}] · 飞星四化"
                            FlyDisplayMode.BIRTH_SIHUA -> "生年四化总览 [${ziWeiChart.lunarDate.yearStem.zhName}干]"
                            FlyDisplayMode.DAXIAN_SIHUA -> "当前大限四化 · ${ziWeiChart.activeDaXianPalace.palaceName.zhName}(${ziWeiChart.activeDaXianPalace.daXianRange}岁)"
                            FlyDisplayMode.LIUNIAN_SIHUA -> "${ziWeiChart.targetYear}流年四化 [${ziWeiChart.liuNianStem.zhName}干]"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = activePalace.palaceName.domainSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (flyDisplayMode == FlyDisplayMode.BIRTH_SIHUA) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ziWeiChart.birthSiHuaSummary.forEach { (type, starName) ->
                        val holder = ziWeiChart.palacesByBranch.values.firstOrNull { p ->
                            p.stars.any { it.name == starName }
                        }
                        SiHuaDetailRow(
                            type = type,
                            headline = "${starName}${type.zhName} 落入 ${holder?.palaceName?.zhName ?: ""} [${holder?.stemBranchLabel ?: ""}]",
                            subtitle = type.meaning,
                            astroColors = astroColors,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedArrows.forEach { arrow ->
                        val tag = when {
                            arrow.isSelfOut -> "离心自化（能量外泄/自我转化）"
                            arrow.isOppositeHit -> "冲照对宫（强烈引动对宫）"
                            else -> arrow.siHuaType.meaning
                        }
                        SiHuaDetailRow(
                            type = arrow.siHuaType,
                            headline = arrow.description,
                            subtitle = tag,
                            astroColors = astroColors,
                        )
                    }
                }
            }

            // Palace Star Roster
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${activePalace.palaceName.zhName}星曜配置（大限 ${activePalace.daXianRange} 岁）",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (activePalace.stars.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "本宫无主星，借对宫星曜参断",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        activePalace.stars.forEach { star ->
                            val chipColor = when (star.category) {
                                StarCategory.MAIN -> astroColors.mainStar
                                StarCategory.AUSPICIOUS -> astroColors.auspiciousStar
                                StarCategory.MALEFIC -> astroColors.maleficStar
                                StarCategory.MINOR -> astroColors.minorStar
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = chipColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, chipColor.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = buildString {
                                        append(star.name)
                                        if (star.brightness.isNotEmpty()) append("·${star.brightness}")
                                        if (star.birthSiHua != null) append(" [生${star.birthSiHua.shortLabel}]")
                                        if (star.selfOutSiHua != null) append(" [自${star.selfOutSiHua.shortLabel}]")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = chipColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onNavigateToSiHuaAnalysis,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ziwei_ai_sihua_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("专家解析本盘飞星四化与运势")
            }
        }
    }
}

@Composable
private fun SiHuaDetailRow(
    type: SiHuaType,
    headline: String,
    subtitle: String,
    astroColors: AstroColorPalette,
) {
    val color = astroColors.colorForSiHua(type)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.09f))
            .border(0.7.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = color,
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = type.shortLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.background,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun AstroColorPalette.colorForSiHua(type: SiHuaType): Color = when (type) {
    SiHuaType.LU -> huaLu
    SiHuaType.QUAN -> huaQuan
    SiHuaType.KE -> huaKe
    SiHuaType.JI -> huaJi
}
