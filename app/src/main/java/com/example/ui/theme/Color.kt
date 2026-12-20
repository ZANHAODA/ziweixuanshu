package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Obsidian & Gold Palette (玄夜鎏金)
val ObsidianVoid = Color(0xFF0D0B14)
val ObsidianSurface = Color(0xFF151221)
val ObsidianSurfaceHigh = Color(0xFF1F1B2E)
val ObsidianSurfaceHighest = Color(0xFF2B2540)
val ObsidianOutline = Color(0xFF3E3659)
val ObsidianOutlineSubtle = Color(0xFF28223C)

val ImperialGold = Color(0xFFE5BE6A)
val ImperialGoldBright = Color(0xFFF6D992)
val ImperialGoldDim = Color(0xFF9F7E39)
val OnImperialGold = Color(0xFF241A04)
val GoldContainer = Color(0xFF3B2E12)
val OnGoldContainer = Color(0xFFFFE4A8)

val CinnabarRed = Color(0xFFE0534A)
val OnCinnabar = Color(0xFFFFFFFF)
val CinnabarContainer = Color(0xFF471817)
val OnCinnabarContainer = Color(0xFFFFDAD6)

val CeladonJade = Color(0xFF48C78E)
val OnCeladon = Color(0xFF05291A)
val CeladonContainer = Color(0xFF123B2A)
val OnCeladonContainer = Color(0xFFAEF6D0)

val XuanParchmentText = Color(0xFFF2ECE1)
val XuanMutedText = Color(0xFFB5AC9E)
val XuanDimText = Color(0xFF7D746B)

// Five Elements (五行) Colors
val ElementWood = Color(0xFF4ADE80)
val ElementFire = Color(0xFFF87171)
val ElementEarth = Color(0xFFE6B85C)
val ElementMetal = Color(0xFFE2E8F0)
val ElementWater = Color(0xFF60A5FA)

// Four Transformations (四化 禄权科忌) Semantic Colors
val SiHuaLuColor = Color(0xFF34D399)    // 化禄 - 碧玉绿
val SiHuaQuanColor = Color(0xFFF59E0B)  // 化权 - 帝王琥珀
val SiHuaKeColor = Color(0xFF60A5FA)    // 化科 - 青霄蓝
val SiHuaJiColor = Color(0xFFFB7185)    // 化忌 - 朱砂绯红

// Star Tier Colors
val MainStarColor = Color(0xFFFFE099)
val AuspiciousStarColor = Color(0xFF7DD3FC)
val MaleficStarColor = Color(0xFFFCA5A5)
val MinorStarColor = Color(0xFFA79FB3)

@Immutable
data class AstroColorPalette(
    val wood: Color = ElementWood,
    val fire: Color = ElementFire,
    val earth: Color = ElementEarth,
    val metal: Color = ElementMetal,
    val water: Color = ElementWater,
    val huaLu: Color = SiHuaLuColor,
    val huaQuan: Color = SiHuaQuanColor,
    val huaKe: Color = SiHuaKeColor,
    val huaJi: Color = SiHuaJiColor,
    val mainStar: Color = MainStarColor,
    val auspiciousStar: Color = AuspiciousStarColor,
    val maleficStar: Color = MaleficStarColor,
    val minorStar: Color = MinorStarColor,
    val goldAccent: Color = ImperialGold,
    val cardBorder: Color = ObsidianOutline,
    val subtleBorder: Color = ObsidianOutlineSubtle,
)

val LocalAstroColors = staticCompositionLocalOf { AstroColorPalette() }
