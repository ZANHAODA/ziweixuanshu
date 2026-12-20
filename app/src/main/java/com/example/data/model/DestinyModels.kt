package com.example.data.model

enum class Gender(val label: String) {
    MALE("乾造 (男)"),
    FEMALE("坤造 (女)");

    companion object {
        fun fromString(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class AnalysisType(val title: String, val subtitle: String) {
    COMPREHENSIVE("综合全盘详批", "紫微斗数与四柱八字合参，全面解读格局、性格、事业、财运与情感"),
    ZIWEI_SIHUA("飞星四化秘断", "深度解析生年四化、宫干飞星、自化象义与三方四正联动"),
    BAZI_DESTINY("八字用神精析", "剖析日主旺衰、十神组合、格局喜忌与五行调候建议"),
    ANNUAL_FORTUNE("流年运势精测", "结合流年太岁、流年四化与流月趋势，精准把握当年机遇与避忌"),
    DECADE_FORTUNE("十年大限推演", "洞察当前大限与大运交接节点，规划中长期人生战略");

    companion object {
        fun fromString(raw: String?): AnalysisType =
            entries.firstOrNull { it.name == raw } ?: COMPREHENSIVE
    }
}

enum class PaymentMethod(val zhName: String, val shortTag: String, val apiCode: String) {
    WECHAT("微信支付", "微信", "WECHAT"),
    ALIPAY("支付宝", "支付宝", "ALIPAY");

    companion object {
        fun fromString(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw || it.apiCode == raw } ?: WECHAT
    }
}

data class BirthProfile(
    val id: String = "",
    val name: String = "",
    val gender: String = Gender.MALE.name,
    val birthYear: Long = 1995L,
    val birthMonth: Long = 8L,
    val birthDay: Long = 18L,
    val birthHour: Long = 10L,
    val birthMinute: Long = 30L,
    val birthPlace: String = "",
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    fun resolvedGender(): Gender = Gender.fromString(gender)
}

data class AnalysisRecord(
    val id: String = "",
    val profileId: String = "",
    val profileName: String = "",
    val analysisType: String = AnalysisType.COMPREHENSIVE.name,
    val targetYear: Long = 2026L,
    val summary: String = "",
    val content: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    fun resolvedAnalysisType(): AnalysisType = AnalysisType.fromString(analysisType)
}

data class PaymentOrder(
    val id: Long = 0L,
    val orderNo: String,
    val unlockKey: String,
    val profileName: String,
    val productTitle: String,
    val amountYuan: String,
    val paymentMethod: PaymentMethod,
    val payerNote: String,
    val createdAt: Long,
)

/**
 * Consumer-facing pricing catalog loaded from the merchant backend (with sensible display defaults).
 * All merchant QR codes, WeChat/Alipay merchant keys, and bank settlement accounts stay strictly on the server.
 */
data class PricingCatalog(
    val singleReadingPriceYuan: String = "19.90",
    val singleReadingAmountFen: Int = 1990,
    val vipUnlockPriceYuan: String = "68.00",
    val vipUnlockAmountFen: Int = 6800,
)
