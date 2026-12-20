package com.example.engine

import com.example.data.model.Gender
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.abs

data class BaZiPillar(
    val title: String,
    val stem: HeavenlyStem,
    val branch: EarthlyBranch,
    val stemTenGod: String,
    val hiddenStemDetails: List<Pair<HeavenlyStem, TenGod>>,
    val naYin: String,
    val lifeStage: String,
    val kongWang: String,
) {
    val ganZhi: String get() = "${stem.zhName}${branch.zhName}"
}

data class DaYunPillar(
    val index: Int,
    val startAge: Int,
    val startYear: Int,
    val stem: HeavenlyStem,
    val branch: EarthlyBranch,
    val stemTenGod: TenGod,
    val branchMainTenGod: TenGod,
    val naYin: String,
) {
    val ganZhi: String get() = "${stem.zhName}${branch.zhName}"
    val ageRange: String get() = "${startAge}-${startAge + 9}岁"
}

data class LiuNianInfo(
    val year: Int,
    val nominalAge: Int,
    val stem: HeavenlyStem,
    val branch: EarthlyBranch,
    val stemTenGod: TenGod,
    val branchMainTenGod: TenGod,
    val naYin: String,
) {
    val ganZhi: String get() = "${stem.zhName}${branch.zhName}"
}

data class BaZiChart(
    val yearPillar: BaZiPillar,
    val monthPillar: BaZiPillar,
    val dayPillar: BaZiPillar,
    val hourPillar: BaZiPillar,
    val dayMaster: HeavenlyStem,
    val elementScores: Map<FiveElement, Float>,
    val dayMasterStrength: String,
    val strengthScore: Int,
    val favorableElements: List<FiveElement>,
    val unfavorableElements: List<FiveElement>,
    val startDaYunAge: Int,
    val daYunList: List<DaYunPillar>,
    val patternTitle: String,
    val zodiac: String,
) {
    val pillars: List<BaZiPillar> get() = listOf(yearPillar, monthPillar, dayPillar, hourPillar)

    fun liuNianFor(targetYear: Int, birthYear: Int): LiuNianInfo {
        val stem = HeavenlyStem.fromIndex((targetYear - 4) % 10)
        val branch = EarthlyBranch.fromIndex((targetYear - 4) % 12)
        val mainHidden = branch.hiddenStems.first()
        return LiuNianInfo(
            year = targetYear,
            nominalAge = (targetYear - birthYear + 1).coerceAtLeast(1),
            stem = stem,
            branch = branch,
            stemTenGod = TenGod.calculate(dayMaster, stem),
            branchMainTenGod = TenGod.calculate(dayMaster, mainHidden),
            naYin = AstroTables.naYin(stem, branch).first,
        )
    }

    fun toPromptSummary(targetYear: Int, birthYear: Int): String {
        val ln = liuNianFor(targetYear, birthYear)
        val activeDy = daYunList.firstOrNull { ln.nominalAge in it.startAge..(it.startAge + 9) }
        val elementsStr = FiveElement.entries.joinToString("、") { el ->
            "${el.zhName}${"%.0f".format(elementScores[el] ?: 0f)}%"
        }
        return buildString {
            appendLine("【四柱八字】")
            appendLine("年柱：${yearPillar.ganZhi}（${yearPillar.stemTenGod} / 纳音${yearPillar.naYin} / 藏干${yearPillar.hiddenStemDetails.joinToString("") { it.first.zhName }}）")
            appendLine("月柱：${monthPillar.ganZhi}（${monthPillar.stemTenGod} / 纳音${monthPillar.naYin} / 藏干${monthPillar.hiddenStemDetails.joinToString("") { it.first.zhName }}）")
            appendLine("日柱：${dayPillar.ganZhi}（日主${dayMaster.zhName}${dayMaster.element.zhName} / 纳音${dayPillar.naYin} / 坐支藏干${dayPillar.hiddenStemDetails.joinToString("") { it.first.zhName }}）")
            appendLine("时柱：${hourPillar.ganZhi}（${hourPillar.stemTenGod} / 纳音${hourPillar.naYin} / 藏干${hourPillar.hiddenStemDetails.joinToString("") { it.first.zhName }}）")
            appendLine("格局参考：$patternTitle ｜ 日主强弱：$dayMasterStrength（指数$strengthScore/100）")
            appendLine("五行占比：$elementsStr")
            appendLine("喜用五行：${favorableElements.joinToString("、") { it.zhName }} ｜ 忌神五行：${unfavorableElements.joinToString("、") { it.zhName }}")
            if (activeDy != null) {
                appendLine("当前大运：${activeDy.ganZhi}（${activeDy.ageRange}，${activeDy.stemTenGod.zhName}/${activeDy.branchMainTenGod.zhName}）")
            }
            appendLine("目标流年：${targetYear}年 ${ln.ganZhi}（虚岁${ln.nominalAge}岁，${ln.stemTenGod.zhName}/${ln.branchMainTenGod.zhName}）")
        }
    }
}

object BaZiCalculator {

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        gender: Gender,
    ): BaZiChart {
        val safeYear = year.coerceIn(1901, 2099)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, LunarCalendarConverter.maxDaysInMonth(safeYear, safeMonth))
        val safeHour = hour.coerceIn(0, 23)

        // 1. Year Pillar (switches at 立春 in February)
        val liChunDay = LunarCalendarConverter.jieDayOfMonth(safeYear, 2)
        val baziYear = if (safeMonth < 2 || (safeMonth == 2 && safeDay < liChunDay)) {
            safeYear - 1
        } else {
            safeYear
        }
        val yearStem = HeavenlyStem.fromIndex((baziYear - 4) % 10)
        val yearBranch = EarthlyBranch.fromIndex((baziYear - 4) % 12)

        // 2. Month Pillar (switches at each month's Jie solar term)
        val jieDay = LunarCalendarConverter.jieDayOfMonth(safeYear, safeMonth)
        // Month branch index: Feb(立春)->寅(2), Mar(惊蛰)->卯(3), ..., Jan(小寒)->丑(1)
        val monthBranchIndex = if (safeDay >= jieDay) {
            (safeMonth) % 12
        } else {
            (safeMonth + 11) % 12
        }
        val monthBranch = EarthlyBranch.fromIndex(monthBranchIndex)
        // 五虎遁年起月诀: 甲己之年丙作首 (寅月天干)
        val yinMonthStemIdx = (yearStem.ordinal % 5) * 2 + 2
        val monthOffsetFromYin = (monthBranchIndex - 2 + 12) % 12
        val monthStem = HeavenlyStem.fromIndex(yinMonthStemIdx + monthOffsetFromYin)

        // 3. Day Pillar (Julian Day Number anchored at 1900-01-01 = 甲戌, index 10 in 60-JiaZi)
        // Note: 23:00 (晚子时) advances day stem/branch to next day
        val dayCal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(safeYear, safeMonth - 1, safeDay)
            if (safeHour == 23) add(Calendar.DAY_OF_MONTH, 1)
        }
        val jdn = LunarCalendarConverter.julianDayNumber(
            dayCal.get(Calendar.YEAR),
            dayCal.get(Calendar.MONTH) + 1,
            dayCal.get(Calendar.DAY_OF_MONTH)
        )
        val baseJdn1900Jan1 = LunarCalendarConverter.julianDayNumber(1900, 1, 1)
        val dayJiaZi = (((jdn - baseJdn1900Jan1) + 10) % 60 + 60) % 60
        val dayStem = HeavenlyStem.fromIndex((dayJiaZi % 10).toInt())
        val dayBranch = EarthlyBranch.fromIndex((dayJiaZi % 12).toInt())

        // 4. Hour Pillar (五鼠遁日起时诀: 甲己还加甲)
        val hourBranch = EarthlyBranch.fromHour(safeHour)
        val ziHourStemIdx = (dayStem.ordinal % 5) * 2
        val hourStem = HeavenlyStem.fromIndex(ziHourStemIdx + hourBranch.ordinal)

        fun buildPillar(title: String, stem: HeavenlyStem, branch: EarthlyBranch, isDay: Boolean): BaZiPillar {
            val kw = AstroTables.kongWang(stem, branch)
            return BaZiPillar(
                title = title,
                stem = stem,
                branch = branch,
                stemTenGod = if (isDay) "日主" else TenGod.calculate(dayStem, stem).zhName,
                hiddenStemDetails = branch.hiddenStems.map { hs -> hs to TenGod.calculate(dayStem, hs) },
                naYin = AstroTables.naYin(stem, branch).first,
                lifeStage = AstroTables.lifeStage(dayStem, branch),
                kongWang = "${kw.first.zhName}${kw.second.zhName}",
            )
        }

        val yearPillar = buildPillar("年柱", yearStem, yearBranch, false)
        val monthPillar = buildPillar("月柱", monthStem, monthBranch, false)
        val dayPillar = buildPillar("日柱", dayStem, dayBranch, true)
        val hourPillar = buildPillar("时柱", hourStem, hourBranch, false)

        // 5. Weighted Five Elements Energy Distribution (月令占最大权重)
        val rawScores = mutableMapOf<FiveElement, Float>().apply {
            FiveElement.entries.forEach { put(it, 0f) }
        }
        fun addScore(el: FiveElement, weight: Float) {
            rawScores[el] = (rawScores[el] ?: 0f) + weight
        }
        addScore(yearStem.element, 10f)
        addScore(monthStem.element, 12f)
        addScore(dayStem.element, 12f)
        addScore(hourStem.element, 10f)

        val branchWeights = listOf(
            yearBranch to 12f,
            monthBranch to 36f, // 月令提纲
            dayBranch to 14f,
            hourBranch to 12f,
        )
        branchWeights.forEach { (branch, totalW) ->
            val hidden = branch.hiddenStems
            when (hidden.size) {
                1 -> addScore(hidden[0].element, totalW)
                2 -> {
                    addScore(hidden[0].element, totalW * 0.7f)
                    addScore(hidden[1].element, totalW * 0.3f)
                }
                else -> {
                    addScore(hidden[0].element, totalW * 0.6f)
                    addScore(hidden[1].element, totalW * 0.25f)
                    addScore(hidden[2].element, totalW * 0.15f)
                }
            }
        }
        val total = rawScores.values.sum().coerceAtLeast(1f)
        val percentScores = rawScores.mapValues { (_, v) -> (v / total) * 100f }

        // 6. Day Master Strength & YongShen (扶抑用神)
        val selfSupportPct = (percentScores[dayStem.element] ?: 0f) +
            (percentScores[dayStem.element.generatedBy()] ?: 0f)
        val strengthScore = selfSupportPct.toInt().coerceIn(5, 95)
        val (strengthLabel, favorable, unfavorable) = when {
            strengthScore >= 56 -> Triple(
                "身强",
                listOf(dayStem.element.generates(), dayStem.element.overcomes(), dayStem.element.overcomeBy()),
                listOf(dayStem.element, dayStem.element.generatedBy()),
            )
            strengthScore <= 42 -> Triple(
                "身弱",
                listOf(dayStem.element.generatedBy(), dayStem.element),
                listOf(dayStem.element.overcomeBy(), dayStem.element.overcomes(), dayStem.element.generates()),
            )
            else -> Triple(
                "中和偏衡",
                listOf(dayStem.element.generates(), dayStem.element.generatedBy()),
                listOf(dayStem.element.overcomeBy()),
            )
        }

        // 7. Pattern Title based on Month Branch main hidden stem TenGod
        val monthMainTenGod = TenGod.calculate(dayStem, monthBranch.hiddenStems.first())
        val patternTitle = when (monthMainTenGod) {
            TenGod.BI_JIAN -> "建禄格"
            TenGod.JIE_CAI -> "阳刃/月劫格"
            else -> "${monthMainTenGod.zhName}格"
        }

        // 8. Da Yun (大运)
        val isForward = (yearStem.yinYang == YinYang.YANG && gender == Gender.MALE) ||
            (yearStem.yinYang == YinYang.YIN && gender == Gender.FEMALE)
        val daysToJie = if (isForward) {
            if (safeDay < jieDay) {
                jieDay - safeDay
            } else {
                val nextMonth = if (safeMonth == 12) 1 else safeMonth + 1
                val nextYear = if (safeMonth == 12) safeYear + 1 else safeYear
                val nextJie = LunarCalendarConverter.jieDayOfMonth(nextYear, nextMonth)
                (LunarCalendarConverter.maxDaysInMonth(safeYear, safeMonth) - safeDay) + nextJie
            }
        } else {
            if (safeDay >= jieDay) {
                safeDay - jieDay
            } else {
                val prevMonth = if (safeMonth == 1) 12 else safeMonth - 1
                val prevYear = if (safeMonth == 1) safeYear - 1 else safeYear
                val prevJie = LunarCalendarConverter.jieDayOfMonth(prevYear, prevMonth)
                safeDay + (LunarCalendarConverter.maxDaysInMonth(prevYear, prevMonth) - prevJie)
            }
        }
        val startAge = (abs(daysToJie) / 3).coerceIn(1, 10)
        val daYunList = (1..8).map { step ->
            val delta = if (isForward) step else -step
            val dyStem = HeavenlyStem.fromIndex(monthStem.ordinal + delta)
            val dyBranch = EarthlyBranch.fromIndex(monthBranch.ordinal + delta)
            val age = startAge + (step - 1) * 10
            DaYunPillar(
                index = step,
                startAge = age,
                startYear = safeYear + age - 1,
                stem = dyStem,
                branch = dyBranch,
                stemTenGod = TenGod.calculate(dayStem, dyStem),
                branchMainTenGod = TenGod.calculate(dayStem, dyBranch.hiddenStems.first()),
                naYin = AstroTables.naYin(dyStem, dyBranch).first,
            )
        }

        return BaZiChart(
            yearPillar = yearPillar,
            monthPillar = monthPillar,
            dayPillar = dayPillar,
            hourPillar = hourPillar,
            dayMaster = dayStem,
            elementScores = percentScores,
            dayMasterStrength = strengthLabel,
            strengthScore = strengthScore,
            favorableElements = favorable,
            unfavorableElements = unfavorable,
            startDaYunAge = startAge,
            daYunList = daYunList,
            patternTitle = patternTitle,
            zodiac = yearBranch.zodiac,
        )
    }
}
