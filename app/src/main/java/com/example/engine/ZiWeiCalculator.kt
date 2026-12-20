package com.example.engine

import com.example.data.model.Gender

enum class StarCategory {
    MAIN,        // 十四主星
    AUSPICIOUS,  // 六吉星 + 禄存/天马
    MALEFIC,     // 六煞星
    MINOR,       // 红鸾/天喜等辅星
}

data class StarPlacement(
    val name: String,
    val category: StarCategory,
    val brightness: String = "",
    val birthSiHua: SiHuaType? = null,
    val selfOutSiHua: SiHuaType? = null,      // 离心自化 (本宫天干化本宫星)
    val selfInSiHua: SiHuaType? = null,       // 向心自化 (对宫天干化本宫星 -> 或本宫化入对宫)
)

data class FlyingSiHuaArrow(
    val sourceBranchIndex: Int,
    val sourcePalaceName: String,
    val sourceStem: HeavenlyStem,
    val siHuaType: SiHuaType,
    val starName: String,
    val targetBranchIndex: Int,
    val targetPalaceName: String,
    val isSelfOut: Boolean,     // 离心自化 (飞回本宫)
    val isOppositeHit: Boolean, // 冲/照对宫 (向心自化或冲对宫)
) {
    val description: String
        get() = when {
            isSelfOut -> "${sourcePalaceName}(${sourceStem.zhName}) ${starName}${siHuaType.zhName} → 自化${siHuaType.shortLabel}"
            isOppositeHit -> "${sourcePalaceName}(${sourceStem.zhName}) ${starName}${siHuaType.zhName} → 飞入对宫${targetPalaceName}"
            else -> "${sourcePalaceName}(${sourceStem.zhName}) ${starName}${siHuaType.zhName} → 飞入${targetPalaceName}"
        }
}

data class ZiWeiPalace(
    val branch: EarthlyBranch,
    val stem: HeavenlyStem,
    val palaceName: ZiWeiPalaceName,
    val isBodyPalace: Boolean,
    val daXianStartAge: Int,
    val daXianEndAge: Int,
    val stars: List<StarPlacement>,
    val flyingArrows: List<FlyingSiHuaArrow>,
) {
    val branchIndex: Int get() = branch.ordinal
    val stemBranchLabel: String get() = "${stem.zhName}${branch.zhName}"
    val daXianRange: String get() = "$daXianStartAge-$daXianEndAge"
    val mainStars: List<StarPlacement> get() = stars.filter { it.category == StarCategory.MAIN }
    val auxStars: List<StarPlacement> get() = stars.filter { it.category != StarCategory.MAIN }
}

data class ZiWeiChart(
    val lunarDate: LunarDate,
    val bureau: FiveElementBureau,
    val mingBranchIndex: Int,
    val shenBranchIndex: Int,
    val mingZhu: String,
    val shenZhu: String,
    val palacesByBranch: Map<Int, ZiWeiPalace>,
    val birthSiHuaSummary: List<Pair<SiHuaType, String>>,
    val targetYear: Int,
    val liuNianBranchIndex: Int,
    val liuNianStem: HeavenlyStem,
    val liuNianSiHua: Map<SiHuaType, String>,
    val currentNominalAge: Int,
    val activeDaXianBranchIndex: Int,
) {
    val mingPalace: ZiWeiPalace get() = palacesByBranch.getValue(mingBranchIndex)
    val activeDaXianPalace: ZiWeiPalace get() = palacesByBranch.getValue(activeDaXianBranchIndex)
    val liuNianPalace: ZiWeiPalace get() = palacesByBranch.getValue(liuNianBranchIndex)

    fun palaceAt(branchIndex: Int): ZiWeiPalace =
        palacesByBranch.getValue(((branchIndex % 12) + 12) % 12)

    fun sanFangSiZheng(branchIndex: Int): Set<Int> {
        val norm = ((branchIndex % 12) + 12) % 12
        return setOf(
            norm,
            (norm + 6) % 12,
            (norm + 4) % 12,
            (norm + 8) % 12,
        )
    }

    fun flyingArrowsFrom(branchIndex: Int): List<FlyingSiHuaArrow> =
        palaceAt(branchIndex).flyingArrows

    fun toPromptSummary(): String = buildString {
        appendLine("【紫微斗数命盘与飞星四化】")
        appendLine("农历：${lunarDate.fullLunarLabel} ｜ 五行局：${bureau.zhName} ｜ 命主：$mingZhu ｜ 身主：$shenZhu")
        val birthSh = birthSiHuaSummary.joinToString("、") { (t, s) -> "$s${t.zhName}" }
        appendLine("生年四化（${lunarDate.yearStem.zhName}干）：$birthSh")
        appendLine("当前大限：${activeDaXianPalace.palaceName.zhName}（${activeDaXianPalace.stemBranchLabel}，${activeDaXianPalace.daXianRange}岁）")
        val dxSh = activeDaXianPalace.stem.siHuaMap().entries.joinToString("、") { (t, s) -> "$s${t.zhName}" }
        appendLine("大限四化（${activeDaXianPalace.stem.zhName}干）：$dxSh")
        val lnSh = liuNianSiHua.entries.joinToString("、") { (t, s) -> "$s${t.zhName}" }
        appendLine("目标流年：${targetYear}年（虚岁${currentNominalAge}岁，流年命宫在${liuNianPalace.branch.zhName}宫/${liuNianPalace.palaceName.zhName}，${liuNianStem.zhName}干四化：$lnSh）")
        appendLine("十二宫详表：")
        ZiWeiPalaceName.entries.forEach { pName ->
            val p = palacesByBranch.values.first { it.palaceName == pName }
            val starsDesc = p.stars.joinToString(" ") { st ->
                buildString {
                    append(st.name)
                    if (st.brightness.isNotEmpty()) append("(${st.brightness})")
                    if (st.birthSiHua != null) append("[生${st.birthSiHua.shortLabel}]")
                    if (st.selfOutSiHua != null) append("[自化${st.selfOutSiHua.shortLabel}]")
                }
            }.ifBlank { "空宫(借对宫)" }
            val flyDesc = p.flyingArrows.joinToString("；") { arrow ->
                "${arrow.siHuaType.shortLabel}→${arrow.targetPalaceName}(${arrow.starName})"
            }
            val bodyTag = if (p.isBodyPalace) "【身宫】" else ""
            appendLine("- ${p.palaceName.zhName}$bodyTag [${p.stemBranchLabel} ${p.daXianRange}岁]：$starsDesc ｜ 飞星：$flyDesc")
        }
    }
}

object ZiWeiCalculator {

    private val MING_ZHU_BY_BRANCH = listOf(
        "贪狼", "巨门", "禄存", "文曲", "廉贞", "武曲",
        "破军", "武曲", "廉贞", "文曲", "禄存", "巨门"
    )

    private val SHEN_ZHU_BY_YEAR_BRANCH = listOf(
        "火星", "天相", "天梁", "天同", "文昌", "天机",
        "火星", "天相", "天梁", "天同", "文昌", "天机"
    )

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        gender: Gender,
        targetYear: Int = 2026,
    ): ZiWeiChart {
        val lunar = LunarCalendarConverter.solarToLunar(year, month, day, hour)
        // Leap month rule in standard Zi Wei: days 1-15 count as current month, 16-30 as next month
        val effectiveMonth = if (lunar.isLeapMonth && lunar.lunarDay > 15) {
            (lunar.lunarMonth % 12) + 1
        } else {
            lunar.lunarMonth
        }
        val shichenIdx = lunar.shichen.ordinal

        // 1. Ming Gong & Shen Gong
        val mingIdx = ((2 + (effectiveMonth - 1) - shichenIdx) % 12 + 12) % 12
        val shenIdx = ((2 + (effectiveMonth - 1) + shichenIdx) % 12 + 12) % 12

        // 2. Palace Heavenly Stems via Wu Hu Dun (五虎遁) from Lunar Year Stem
        val yinStemIdx = (lunar.yearStem.ordinal % 5) * 2 + 2
        val branchStems = (0 until 12).associateWith { branchIdx ->
            val offsetFromYin = (branchIdx - 2 + 12) % 12
            HeavenlyStem.fromIndex(yinStemIdx + offsetFromYin)
        }

        // 3. Palace Names (counter-clockwise from Ming Gong)
        val palaceNameByBranch = mutableMapOf<Int, ZiWeiPalaceName>()
        ZiWeiPalaceName.entries.forEachIndexed { step, name ->
            val bIdx = ((mingIdx - step) % 12 + 12) % 12
            palaceNameByBranch[bIdx] = name
        }

        // 4. Five Element Bureau (五行局)
        val mingStem = branchStems.getValue(mingIdx)
        val mingBranch = EarthlyBranch.fromIndex(mingIdx)
        val bureau = AstroTables.bureauFromMingStemBranch(mingStem, mingBranch)

        // 5. Place Zi Wei & Tian Fu (安紫微、天府星诀)
        val ziWeiIdx = computeZiWeiBranchIndex(lunar.lunarDay, bureau.number)
        val tianFuIdx = ((4 - ziWeiIdx) % 12 + 12) % 12

        val rawStarsByBranch = MutableList(12) { mutableListOf<Pair<String, StarCategory>>() }
        fun place(branchIndex: Int, name: String, category: StarCategory) {
            val idx = ((branchIndex % 12) + 12) % 12
            rawStarsByBranch[idx].add(name to category)
        }

        // 14 Main Stars
        place(ziWeiIdx, "紫微", StarCategory.MAIN)
        place(ziWeiIdx - 1, "天机", StarCategory.MAIN)
        place(ziWeiIdx - 3, "太阳", StarCategory.MAIN)
        place(ziWeiIdx - 4, "武曲", StarCategory.MAIN)
        place(ziWeiIdx - 5, "天同", StarCategory.MAIN)
        place(ziWeiIdx - 8, "廉贞", StarCategory.MAIN)

        place(tianFuIdx, "天府", StarCategory.MAIN)
        place(tianFuIdx + 1, "太阴", StarCategory.MAIN)
        place(tianFuIdx + 2, "贪狼", StarCategory.MAIN)
        place(tianFuIdx + 3, "巨门", StarCategory.MAIN)
        place(tianFuIdx + 4, "天相", StarCategory.MAIN)
        place(tianFuIdx + 5, "天梁", StarCategory.MAIN)
        place(tianFuIdx + 6, "七杀", StarCategory.MAIN)
        place(tianFuIdx + 10, "破军", StarCategory.MAIN)

        // Six Auspicious Stars (六吉星)
        val zuoFuIdx = (4 + (effectiveMonth - 1)) % 12 // 辰宫起正月顺数
        val youBiIdx = ((10 - (effectiveMonth - 1)) % 12 + 12) % 12 // 戌宫起正月逆数
        val wenChangIdx = ((10 - shichenIdx) % 12 + 12) % 12 // 戌宫起子时逆数
        val wenQuIdx = (4 + shichenIdx) % 12 // 辰宫起子时顺数
        place(zuoFuIdx, "左辅", StarCategory.AUSPICIOUS)
        place(youBiIdx, "右弼", StarCategory.AUSPICIOUS)
        place(wenChangIdx, "文昌", StarCategory.AUSPICIOUS)
        place(wenQuIdx, "文曲", StarCategory.AUSPICIOUS)
        place(lunar.yearStem.tianKuiBranchIndex, "天魁", StarCategory.AUSPICIOUS)
        place(lunar.yearStem.tianYueBranchIndex, "天钺", StarCategory.AUSPICIOUS)

        // Lu Cun, Qing Yang, Tuo Luo (禄存、擎羊、陀罗)
        val luCunIdx = lunar.yearStem.luCunBranchIndex
        place(luCunIdx, "禄存", StarCategory.AUSPICIOUS)
        place(luCunIdx + 1, "擎羊", StarCategory.MALEFIC)
        place(luCunIdx - 1, "陀罗", StarCategory.MALEFIC)

        // Tian Ma (天马 by Year Branch Triad)
        val tianMaIdx = when (lunar.yearBranch.ordinal % 4) {
            0 -> 2  // 申子辰 -> 寅
            1 -> 11 // 巳酉丑 -> 亥
            2 -> 8  // 寅午戌 -> 申
            else -> 5 // 亥卯未 -> 巳
        }
        place(tianMaIdx, "天马", StarCategory.AUSPICIOUS)

        // Huo Xing & Ling Xing (火星、铃星)
        val (huoStart, lingStart) = when (lunar.yearBranch.ordinal % 4) {
            2 -> 1 to 3  // 寅午戌: 火起丑, 铃起卯
            0 -> 2 to 10 // 申子辰: 火起寅, 铃起戌
            1 -> 3 to 10 // 巳酉丑: 火起卯, 铃起戌
            else -> 9 to 10 // 亥卯未: 火起酉, 铃起戌
        }
        place(huoStart + shichenIdx, "火星", StarCategory.MALEFIC)
        place(lingStart + shichenIdx, "铃星", StarCategory.MALEFIC)

        // Di Kong & Di Jie (地空、地劫)
        val diKongIdx = ((11 - shichenIdx) % 12 + 12) % 12
        val diJieIdx = (11 + shichenIdx) % 12
        place(diKongIdx, "地空", StarCategory.MALEFIC)
        place(diJieIdx, "地劫", StarCategory.MALEFIC)

        // Hong Luan & Tian Xi (红鸾、天喜)
        val hongLuanIdx = ((3 - lunar.yearBranch.ordinal) % 12 + 12) % 12
        val tianXiIdx = (hongLuanIdx + 6) % 12
        place(hongLuanIdx, "红鸾", StarCategory.MINOR)
        place(tianXiIdx, "天喜", StarCategory.MINOR)

        // Build star -> branch index lookup for Flying Star Four Transformations
        val starToBranch = mutableMapOf<String, Int>()
        rawStarsByBranch.forEachIndexed { bIdx, list ->
            list.forEach { (starName, _) -> starToBranch[starName] = bIdx }
        }

        // 6. Da Xian (大限: 阳男阴女顺行, 阴男阳女逆行)
        val isDaXianClockwise = (lunar.yearStem.yinYang == YinYang.YANG && gender == Gender.MALE) ||
            (lunar.yearStem.yinYang == YinYang.YIN && gender == Gender.FEMALE)
        val daXianByBranch = mutableMapOf<Int, Pair<Int, Int>>()
        for (step in 0 until 12) {
            val bIdx = if (isDaXianClockwise) {
                (mingIdx + step) % 12
            } else {
                ((mingIdx - step) % 12 + 12) % 12
            }
            val startAge = bureau.number + step * 10
            daXianByBranch[bIdx] = startAge to (startAge + 9)
        }

        // 7. Compute Flying Star Four Transformations & Self-Transformations for every palace
        val birthSiHua = lunar.yearStem.siHuaMap()
        val palacesByBranch = (0 until 12).associateWith { bIdx ->
            val stem = branchStems.getValue(bIdx)
            val branch = EarthlyBranch.fromIndex(bIdx)
            val pName = palaceNameByBranch.getValue(bIdx)
            val oppIdx = (bIdx + 6) % 12
            val oppStem = branchStems.getValue(oppIdx)

            val flyingArrows = SiHuaType.entries.mapNotNull { siHuaType ->
                val targetStar = stem.siHuaMap()[siHuaType] ?: return@mapNotNull null
                val targetBranchIdx = starToBranch[targetStar] ?: return@mapNotNull null
                val targetPalaceName = palaceNameByBranch.getValue(targetBranchIdx).zhName
                FlyingSiHuaArrow(
                    sourceBranchIndex = bIdx,
                    sourcePalaceName = pName.zhName,
                    sourceStem = stem,
                    siHuaType = siHuaType,
                    starName = targetStar,
                    targetBranchIndex = targetBranchIdx,
                    targetPalaceName = targetPalaceName,
                    isSelfOut = targetBranchIdx == bIdx,
                    isOppositeHit = targetBranchIdx == oppIdx,
                )
            }

            val starPlacements = rawStarsByBranch[bIdx].map { (starName, cat) ->
                StarPlacement(
                    name = starName,
                    category = cat,
                    brightness = AstroTables.brightnessFor(starName, branch),
                    birthSiHua = lunar.yearStem.siHuaForStar(starName),
                    selfOutSiHua = stem.siHuaForStar(starName),
                    selfInSiHua = oppStem.siHuaForStar(starName),
                )
            }

            val (dxStart, dxEnd) = daXianByBranch.getValue(bIdx)
            ZiWeiPalace(
                branch = branch,
                stem = stem,
                palaceName = pName,
                isBodyPalace = bIdx == shenIdx,
                daXianStartAge = dxStart,
                daXianEndAge = dxEnd,
                stars = starPlacements,
                flyingArrows = flyingArrows,
            )
        }

        // 8. Target Year Liu Nian & Active Da Xian
        val nominalAge = (targetYear - lunar.lunarYear + 1).coerceAtLeast(1)
        val activeDaXianIdx = daXianByBranch.entries.firstOrNull { (_, range) ->
            nominalAge in range.first..range.second
        }?.key ?: mingIdx
        val liuNianStem = HeavenlyStem.fromIndex((targetYear - 4) % 10)
        val liuNianBranchIdx = ((targetYear - 4) % 12 + 12) % 12

        return ZiWeiChart(
            lunarDate = lunar,
            bureau = bureau,
            mingBranchIndex = mingIdx,
            shenBranchIndex = shenIdx,
            mingZhu = MING_ZHU_BY_BRANCH[mingIdx],
            shenZhu = SHEN_ZHU_BY_YEAR_BRANCH[lunar.yearBranch.ordinal],
            palacesByBranch = palacesByBranch,
            birthSiHuaSummary = SiHuaType.entries.map { it to birthSiHua.getValue(it) },
            targetYear = targetYear,
            liuNianBranchIndex = liuNianBranchIdx,
            liuNianStem = liuNianStem,
            liuNianSiHua = liuNianStem.siHuaMap(),
            currentNominalAge = nominalAge,
            activeDaXianBranchIndex = activeDaXianIdx,
        )
    }

    /**
     * Exact traditional Zi Wei Star placement algorithm (安紫微星诀):
     * Find smallest non-negative x such that (lunarDay + x) is divisible by bureauNum.
     * Let q = (lunarDay + x) / bureauNum.
     * If x == 0: branch = (2 + q - 1) % 12
     * If x is even: branch = (2 + q - 1 + x) % 12
     * If x is odd: branch = (2 + q - 1 - x) % 12
     */
    private fun computeZiWeiBranchIndex(lunarDay: Int, bureauNum: Int): Int {
        val rem = lunarDay % bureauNum
        val x = if (rem == 0) 0 else (bureauNum - rem)
        val q = (lunarDay + x) / bureauNum
        val raw = when {
            x == 0 -> 2 + q - 1
            x % 2 == 0 -> 2 + q - 1 + x
            else -> 2 + q - 1 - x
        }
        return ((raw % 12) + 12) % 12
    }
}
