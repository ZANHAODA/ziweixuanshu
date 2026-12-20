package com.example.engine

enum class FiveElement(val zhName: String, val index: Int) {
    WOOD("木", 0),
    FIRE("火", 1),
    EARTH("土", 2),
    METAL("金", 3),
    WATER("水", 4);

    fun generates(): FiveElement = entries[(index + 1) % 5]
    fun overcomes(): FiveElement = entries[(index + 2) % 5]
    fun overcomeBy(): FiveElement = entries[(index + 3) % 5]
    fun generatedBy(): FiveElement = entries[(index + 4) % 5]
}

enum class YinYang(val zhName: String) {
    YANG("阳"),
    YIN("阴"),
}

enum class SiHuaType(val zhName: String, val shortLabel: String, val meaning: String) {
    LU("化禄", "禄", "财禄机遇、缘分顺遂、丰盈生发"),
    QUAN("化权", "权", "掌权主事、行动力强、竞争掌控"),
    KE("化科", "科", "名望贵人、文昌智慧、解厄缓冲"),
    JI("化忌", "忌", "执念业力、变动阻滞、聚焦收束");
}

enum class HeavenlyStem(
    val zhName: String,
    val element: FiveElement,
    val yinYang: YinYang,
    val luStar: String,
    val quanStar: String,
    val keStar: String,
    val jiStar: String,
    val luCunBranchIndex: Int,
    val tianKuiBranchIndex: Int,
    val tianYueBranchIndex: Int,
) {
    JIA("甲", FiveElement.WOOD, YinYang.YANG, "廉贞", "破军", "武曲", "太阳", 2, 1, 7),
    YI("乙", FiveElement.WOOD, YinYang.YIN, "天机", "天梁", "紫微", "太阴", 3, 0, 8),
    BING("丙", FiveElement.FIRE, YinYang.YANG, "天同", "天机", "文昌", "廉贞", 5, 11, 9),
    DING("丁", FiveElement.FIRE, YinYang.YIN, "太阴", "天同", "天机", "巨门", 6, 11, 9),
    WU("戊", FiveElement.EARTH, YinYang.YANG, "贪狼", "太阴", "右弼", "天机", 5, 1, 7),
    JI("己", FiveElement.EARTH, YinYang.YIN, "武曲", "贪狼", "天梁", "文曲", 6, 0, 8),
    GENG("庚", FiveElement.METAL, YinYang.YANG, "太阳", "武曲", "太阴", "天同", 8, 1, 7),
    XIN("辛", FiveElement.METAL, YinYang.YIN, "巨门", "太阳", "文曲", "文昌", 9, 6, 2),
    REN("壬", FiveElement.WATER, YinYang.YANG, "天梁", "紫微", "左辅", "武曲", 11, 3, 5),
    GUI("癸", FiveElement.WATER, YinYang.YIN, "破军", "巨门", "太阴", "贪狼", 0, 3, 5);

    fun siHuaMap(): Map<SiHuaType, String> = mapOf(
        SiHuaType.LU to luStar,
        SiHuaType.QUAN to quanStar,
        SiHuaType.KE to keStar,
        SiHuaType.JI to jiStar,
    )

    fun siHuaForStar(starName: String): SiHuaType? = when (starName) {
        luStar -> SiHuaType.LU
        quanStar -> SiHuaType.QUAN
        keStar -> SiHuaType.KE
        jiStar -> SiHuaType.JI
        else -> null
    }

    companion object {
        fun fromIndex(idx: Int): HeavenlyStem = entries[((idx % 10) + 10) % 10]
    }
}

enum class EarthlyBranch(
    val zhName: String,
    val element: FiveElement,
    val yinYang: YinYang,
    val zodiac: String,
    val shichenLabel: String,
    val timeRange: String,
    val hiddenStems: List<HeavenlyStem>,
) {
    ZI("子", FiveElement.WATER, YinYang.YANG, "鼠", "子时", "23:00-01:00", listOf(HeavenlyStem.GUI)),
    CHOU("丑", FiveElement.EARTH, YinYang.YIN, "牛", "丑时", "01:00-03:00", listOf(HeavenlyStem.JI, HeavenlyStem.GUI, HeavenlyStem.XIN)),
    YIN("寅", FiveElement.WOOD, YinYang.YANG, "虎", "寅时", "03:00-05:00", listOf(HeavenlyStem.JIA, HeavenlyStem.BING, HeavenlyStem.WU)),
    MAO("卯", FiveElement.WOOD, YinYang.YIN, "兔", "卯时", "05:00-07:00", listOf(HeavenlyStem.YI)),
    CHEN("辰", FiveElement.EARTH, YinYang.YANG, "龙", "辰时", "07:00-09:00", listOf(HeavenlyStem.WU, HeavenlyStem.YI, HeavenlyStem.GUI)),
    SI("巳", FiveElement.FIRE, YinYang.YIN, "蛇", "巳时", "09:00-11:00", listOf(HeavenlyStem.BING, HeavenlyStem.GENG, HeavenlyStem.WU)),
    WU("午", FiveElement.FIRE, YinYang.YANG, "马", "午时", "11:00-13:00", listOf(HeavenlyStem.DING, HeavenlyStem.JI)),
    WEI("未", FiveElement.EARTH, YinYang.YIN, "羊", "未时", "13:00-15:00", listOf(HeavenlyStem.JI, HeavenlyStem.DING, HeavenlyStem.YI)),
    SHEN("申", FiveElement.METAL, YinYang.YANG, "猴", "申时", "15:00-17:00", listOf(HeavenlyStem.GENG, HeavenlyStem.REN, HeavenlyStem.WU)),
    YOU("酉", FiveElement.METAL, YinYang.YIN, "鸡", "酉时", "17:00-19:00", listOf(HeavenlyStem.XIN)),
    XU("戌", FiveElement.EARTH, YinYang.YANG, "狗", "戌时", "19:00-21:00", listOf(HeavenlyStem.WU, HeavenlyStem.XIN, HeavenlyStem.DING)),
    HAI("亥", FiveElement.WATER, YinYang.YIN, "猪", "亥时", "21:00-23:00", listOf(HeavenlyStem.REN, HeavenlyStem.JIA));

    companion object {
        fun fromIndex(idx: Int): EarthlyBranch = entries[((idx % 12) + 12) % 12]

        fun fromHour(hour: Int): EarthlyBranch {
            val normalized = ((hour % 24) + 24) % 24
            val shichenIdx = ((normalized + 1) / 2) % 12
            return entries[shichenIdx]
        }
    }
}

enum class TenGod(val zhName: String, val shortName: String) {
    BI_JIAN("比肩", "比"),
    JIE_CAI("劫财", "劫"),
    SHI_SHEN("食神", "食"),
    SHANG_GUAN("伤官", "伤"),
    PIAN_CAI("偏财", "才"),
    ZHENG_CAI("正财", "财"),
    QI_SHA("七杀", "杀"),
    ZHENG_GUAN("正官", "官"),
    PIAN_YIN("偏印", "枭"),
    ZHENG_YIN("正印", "印");

    companion object {
        fun calculate(dayMaster: HeavenlyStem, target: HeavenlyStem): TenGod {
            val samePolarity = dayMaster.yinYang == target.yinYang
            return when (target.element) {
                dayMaster.element -> if (samePolarity) BI_JIAN else JIE_CAI
                dayMaster.element.generates() -> if (samePolarity) SHI_SHEN else SHANG_GUAN
                dayMaster.element.overcomes() -> if (samePolarity) PIAN_CAI else ZHENG_CAI
                dayMaster.element.overcomeBy() -> if (samePolarity) QI_SHA else ZHENG_GUAN
                else -> if (samePolarity) PIAN_YIN else ZHENG_YIN
            }
        }
    }
}

enum class ZiWeiPalaceName(val zhName: String, val shortName: String, val domainSummary: String) {
    MING("命宫", "命", "先天格局、核心性格、人生主轴"),
    XIONG_DI("兄弟宫", "兄", "手足同侪、合作伙伴、现金流库"),
    FU_QI("夫妻宫", "夫", "婚姻感情、伴侣特质、事业外缘"),
    ZI_NV("子女宫", "子", "子女缘分、桃花享乐、下属合伙"),
    CAI_BO("财帛宫", "财", "赚钱方式、财务格局、资金流转"),
    JI_E("疾厄宫", "疾", "体质健康、情绪抗压、潜意识"),
    QIAN_YI("迁移宫", "迁", "外出发展、社交人脉、外在形象"),
    JIAO_YOU("交友宫", "友", "朋友下属、贵人助力、人际互动"),
    GUAN_LU("官禄宫", "官", "事业发展、职场地位、创业运势"),
    TIAN_ZHAI("田宅宫", "田", "房产不动产、家庭根基、积蓄财库"),
    FU_DE("福德宫", "福", "精神享受、福气修养、来财源头"),
    FU_MU("父母宫", "父", "长辈缘分、文书契约、名声上司");
}

enum class FiveElementBureau(val zhName: String, val number: Int, val element: FiveElement) {
    WATER_2("水二局", 2, FiveElement.WATER),
    WOOD_3("木三局", 3, FiveElement.WOOD),
    METAL_4("金四局", 4, FiveElement.METAL),
    EARTH_5("土五局", 5, FiveElement.EARTH),
    FIRE_6("火六局", 6, FiveElement.FIRE);
}

object AstroTables {
    val NA_YIN_PAIRS = listOf(
        "海中金" to FiveElement.METAL,
        "炉中火" to FiveElement.FIRE,
        "大林木" to FiveElement.WOOD,
        "路旁土" to FiveElement.EARTH,
        "剑锋金" to FiveElement.METAL,
        "山头火" to FiveElement.FIRE,
        "涧下水" to FiveElement.WATER,
        "城头土" to FiveElement.EARTH,
        "白蜡金" to FiveElement.METAL,
        "杨柳木" to FiveElement.WOOD,
        "泉中水" to FiveElement.WATER,
        "屋上土" to FiveElement.EARTH,
        "霹雳火" to FiveElement.FIRE,
        "松柏木" to FiveElement.WOOD,
        "长流水" to FiveElement.WATER,
        "砂中金" to FiveElement.METAL,
        "山下火" to FiveElement.FIRE,
        "平地木" to FiveElement.WOOD,
        "壁上土" to FiveElement.EARTH,
        "金箔金" to FiveElement.METAL,
        "覆灯火" to FiveElement.FIRE,
        "天河水" to FiveElement.WATER,
        "大驿土" to FiveElement.EARTH,
        "钗钏金" to FiveElement.METAL,
        "桑柘木" to FiveElement.WOOD,
        "大溪水" to FiveElement.WATER,
        "沙中土" to FiveElement.EARTH,
        "天上火" to FiveElement.FIRE,
        "石榴木" to FiveElement.WOOD,
        "大海水" to FiveElement.WATER,
    )

    fun jiaZiIndex(stem: HeavenlyStem, branch: EarthlyBranch): Int {
        for (i in 0 until 60) {
            if (i % 10 == stem.ordinal && i % 12 == branch.ordinal) return i
        }
        return 0
    }

    fun naYin(stem: HeavenlyStem, branch: EarthlyBranch): Pair<String, FiveElement> {
        val idx = jiaZiIndex(stem, branch)
        return NA_YIN_PAIRS[idx / 2]
    }

    fun bureauFromMingStemBranch(stem: HeavenlyStem, branch: EarthlyBranch): FiveElementBureau {
        return when (naYin(stem, branch).second) {
            FiveElement.WATER -> FiveElementBureau.WATER_2
            FiveElement.WOOD -> FiveElementBureau.WOOD_3
            FiveElement.METAL -> FiveElementBureau.METAL_4
            FiveElement.EARTH -> FiveElementBureau.EARTH_5
            FiveElement.FIRE -> FiveElementBureau.FIRE_6
        }
    }

    // Twelve Life Stages (十二长生)
    val LIFE_STAGES = listOf("长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养")

    private val CHANG_SHENG_START = mapOf(
        HeavenlyStem.JIA to 11, // 亥
        HeavenlyStem.YI to 6,   // 午
        HeavenlyStem.BING to 2, // 寅
        HeavenlyStem.DING to 9, // 酉
        HeavenlyStem.WU to 2,   // 寅
        HeavenlyStem.JI to 9,   // 酉
        HeavenlyStem.GENG to 5, // 巳
        HeavenlyStem.XIN to 0,  // 子
        HeavenlyStem.REN to 8,  // 申
        HeavenlyStem.GUI to 3,  // 卯
    )

    fun lifeStage(stem: HeavenlyStem, branch: EarthlyBranch): String {
        val start = CHANG_SHENG_START[stem] ?: 0
        val offset = if (stem.yinYang == YinYang.YANG) {
            (branch.ordinal - start + 12) % 12
        } else {
            (start - branch.ordinal + 12) % 12
        }
        return LIFE_STAGES[offset]
    }

    fun kongWang(stem: HeavenlyStem, branch: EarthlyBranch): Pair<EarthlyBranch, EarthlyBranch> {
        val xunStartBranch = (branch.ordinal - stem.ordinal + 12) % 12
        val kw1 = EarthlyBranch.fromIndex(xunStartBranch + 10)
        val kw2 = EarthlyBranch.fromIndex(xunStartBranch + 11)
        return kw1 to kw2
    }

    // Brightness table for 14 Main Stars indexed by EarthlyBranch (子..亥)
    private val STAR_BRIGHTNESS: Map<String, List<String>> = mapOf(
        "紫微" to listOf("平", "庙", "庙", "旺", "得", "旺", "庙", "庙", "旺", "平", "得", "旺"),
        "天机" to listOf("庙", "陷", "得", "旺", "利", "平", "庙", "陷", "得", "旺", "利", "平"),
        "太阳" to listOf("陷", "不", "旺", "庙", "旺", "旺", "庙", "得", "得", "陷", "不", "陷"),
        "武曲" to listOf("旺", "庙", "得", "利", "庙", "平", "旺", "庙", "得", "利", "庙", "平"),
        "天同" to listOf("旺", "不", "利", "平", "平", "庙", "陷", "不", "旺", "平", "平", "庙"),
        "廉贞" to listOf("平", "利", "庙", "平", "利", "陷", "平", "利", "庙", "平", "利", "陷"),
        "天府" to listOf("庙", "庙", "庙", "得", "庙", "得", "旺", "庙", "得", "旺", "庙", "得"),
        "太阴" to listOf("庙", "庙", "旺", "陷", "陷", "陷", "不", "不", "利", "旺", "旺", "庙"),
        "贪狼" to listOf("旺", "庙", "平", "利", "庙", "陷", "旺", "庙", "平", "利", "庙", "陷"),
        "巨门" to listOf("旺", "不", "庙", "庙", "陷", "旺", "旺", "不", "庙", "庙", "陷", "旺"),
        "天相" to listOf("庙", "庙", "庙", "陷", "得", "得", "庙", "得", "庙", "陷", "得", "得"),
        "天梁" to listOf("庙", "旺", "庙", "庙", "旺", "陷", "庙", "旺", "陷", "得", "旺", "陷"),
        "七杀" to listOf("旺", "庙", "庙", "旺", "平", "平", "旺", "庙", "庙", "旺", "平", "平"),
        "破军" to listOf("庙", "旺", "得", "陷", "旺", "平", "庙", "旺", "得", "陷", "旺", "平"),
    )

    fun brightnessFor(starName: String, branch: EarthlyBranch): String {
        return STAR_BRIGHTNESS[starName]?.getOrNull(branch.ordinal) ?: ""
    }
}
