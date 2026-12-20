package com.example.ai

import android.util.Log
import com.example.data.model.AnalysisType
import com.example.data.model.Gender
import com.example.engine.BaZiChart
import com.example.engine.ZiWeiChart
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DestinyAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "timeout",
    "timed out",
    "connection reset",
    "broken pipe",
)

data class AnnualFortuneForecast(
    val targetYear: Int,
    val headline: String,
    val overallScore: Int,
    val careerScore: Int,
    val wealthScore: Int,
    val loveScore: Int,
    val healthScore: Int,
    val siHuaInsight: String,
    val luckyMonths: List<String>,
    val cautionMonths: List<String>,
    val actionTips: List<String>,
)

class DestinyAiService {

    private val masterSystemInstruction = content {
        text(
            """
            你是一位精通子平八字与飞星紫微斗数的资深命理学研专家。
            请严格基于用户提供的真实排盘数据（四柱干支、十神、五行旺衰喜忌、十二宫星曜庙陷、生年四化、自化、宫干飞星四化、大限与流年四化）进行专业分析。
            行文要求：
            1. 典雅清晰，使用简洁中文小标题（如【命格总论】【飞星四化联动】【事业与财运】【感情与人际】【趋避建议】），不要输出 Markdown 代码块。
            2. 结合具体宫位、星曜及化禄/化权/化科/化忌飞星轨迹给出有理有据的推演。
            3. 秉持理性正向、趋吉避凶的现代国学视角，给出务实建议。
            """.trimIndent()
        )
    }

    private fun createReadingModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = masterSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryReadingModel by lazy {
        createReadingModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackReadingModel by lazy {
        createReadingModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val fortuneSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "一句精炼的流年总断语，12至28个汉字"),
            "overallScore" to Schema.integer(description = "综合运势指数，范围45到98"),
            "careerScore" to Schema.integer(description = "事业学业运势指数，范围45到98"),
            "wealthScore" to Schema.integer(description = "财运理财运势指数，范围45到98"),
            "loveScore" to Schema.integer(description = "感情人际运势指数，范围45到98"),
            "healthScore" to Schema.integer(description = "身心健康运势指数，范围45到98"),
            "siHuaInsight" to Schema.string(description = "结合流年四化与原局飞星的关键触发点分析，60至120字"),
            "luckyMonths" to Schema.array(
                items = Schema.string(),
                description = "2至3个高光吉月，如 农历三月、农历八月"
            ),
            "cautionMonths" to Schema.array(
                items = Schema.string(),
                description = "1至2个需谨慎稳健的月份，如 农历六月"
            ),
            "actionTips" to Schema.array(
                items = Schema.string(),
                description = "3条具体可执行的开运与规划建议"
            ),
        )
    )

    private fun createFortuneModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = masterSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = fortuneSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryFortuneModel by lazy {
        createFortuneModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackFortuneModel by lazy {
        createFortuneModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun containsNonTransientSignal(e: Throwable): Boolean {
        val messages = generateSequence(e) { it.cause }
            .mapNotNull { it.message?.lowercase() }
            .toList()
        return messages.any { msg ->
            "app check" in msg ||
                "appcheck" in msg ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (containsNonTransientSignal(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        // FirebaseAIException.from wraps unexpected Ktor/SSE/IO/transport errors in UnknownException.
        if (e is UnknownException) {
            return true
        }
        val causeChain = generateSequence<Throwable>(e) { it.cause }.toList()
        if (causeChain.any { it is IOException }) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(
                TAG,
                "Primary model hit transient error (${e::class.simpleName}, cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message}); falling back",
                e
            )
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, true) }
    }

    suspend fun streamChartAnalysis(
        profileName: String,
        gender: Gender,
        birthYear: Int,
        baZiChart: BaZiChart,
        ziWeiChart: ZiWeiChart,
        analysisType: AnalysisType,
        targetYear: Int,
        customQuestion: String = "",
        onChunk: (String) -> Unit,
    ): String {
        val prompt = buildAnalysisPrompt(
            profileName = profileName,
            gender = gender,
            birthYear = birthYear,
            baZiChart = baZiChart,
            ziWeiChart = ziWeiChart,
            analysisType = analysisType,
            targetYear = targetYear,
            customQuestion = customQuestion,
        )
        return runWithFallback(primaryReadingModel, fallbackReadingModel) { model, isFallback ->
            val accumulated = StringBuilder()
            try {
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            } catch (e: UnknownException) {
                // If SSE streaming fails with a transport/parser UnknownException on fallback
                // before producing text, retry cleanly with unary generateContent.
                if (isFallback && accumulated.isEmpty() && !containsNonTransientSignal(e)) {
                    Log.w(TAG, "Fallback stream hit UnknownException (${e.cause}); retrying unary generateContent", e)
                    val unaryText = model.generateContent(prompt).text.orEmpty()
                    if (unaryText.isNotBlank()) {
                        onChunk(unaryText)
                    }
                    unaryText
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun generateAnnualFortune(
        profileName: String,
        gender: Gender,
        birthYear: Int,
        baZiChart: BaZiChart,
        ziWeiChart: ZiWeiChart,
        targetYear: Int,
    ): AnnualFortuneForecast {
        val prompt = buildString {
            appendLine("请根据以下命主排盘信息，精准测算 ${targetYear} 年的流年运势评分与关键洞察：")
            appendLine("命主：$profileName（${gender.label}）")
            appendLine(baZiChart.toPromptSummary(targetYear, birthYear))
            appendLine(ziWeiChart.toPromptSummary())
        }
        val jsonString = runWithFallback(primaryFortuneModel, fallbackFortuneModel) { model, isFallback ->
            val buffer = StringBuilder()
            try {
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            } catch (e: UnknownException) {
                if (isFallback && buffer.isEmpty() && !containsNonTransientSignal(e)) {
                    Log.w(TAG, "Fallback fortune stream hit UnknownException (${e.cause}); retrying unary generateContent", e)
                    model.generateContent(prompt).text.orEmpty()
                } else {
                    throw e
                }
            }
        }
        require(jsonString.isNotBlank()) { "专家推演暂未返回有效运势数据" }
        val json = JSONObject(jsonString)
        val luckyArr = json.optJSONArray("luckyMonths")
        val cautionArr = json.optJSONArray("cautionMonths")
        val tipsArr = json.optJSONArray("actionTips")

        return AnnualFortuneForecast(
            targetYear = targetYear,
            headline = json.optString("headline", "流年星曜汇聚，稳中求进"),
            overallScore = json.optInt("overallScore", 76).coerceIn(40, 99),
            careerScore = json.optInt("careerScore", 78).coerceIn(40, 99),
            wealthScore = json.optInt("wealthScore", 74).coerceIn(40, 99),
            loveScore = json.optInt("loveScore", 75).coerceIn(40, 99),
            healthScore = json.optInt("healthScore", 80).coerceIn(40, 99),
            siHuaInsight = json.optString("siHuaInsight", ""),
            luckyMonths = List(luckyArr?.length() ?: 0) { luckyArr!!.optString(it) }.filter { it.isNotBlank() },
            cautionMonths = List(cautionArr?.length() ?: 0) { cautionArr!!.optString(it) }.filter { it.isNotBlank() },
            actionTips = List(tipsArr?.length() ?: 0) { tipsArr!!.optString(it) }.filter { it.isNotBlank() },
        )
    }

    private fun buildAnalysisPrompt(
        profileName: String,
        gender: Gender,
        birthYear: Int,
        baZiChart: BaZiChart,
        ziWeiChart: ZiWeiChart,
        analysisType: AnalysisType,
        targetYear: Int,
        customQuestion: String,
    ): String {
        val focusInstruction = when (analysisType) {
            AnalysisType.COMPREHENSIVE ->
                "请做「紫微斗数 + 四柱八字合参」综合全盘详批，涵盖：1.先天格局与核心性格；2.紫微命迁线与飞星四化亮点；3.八字五行喜忌与用神；4.事业发展方向与财运结构；5.感情婚姻与人际互动；6.近三年整体趋避建议。"
            AnalysisType.ZIWEI_SIHUA ->
                "请重点运用「飞星四化紫微斗数」进行秘断解析，涵盖：1.生年禄权科忌落宫深度象义；2.命宫、财帛宫、官禄宫、夫妻宫的宫干飞星轨迹（特别是禄转忌、忌冲对宫、离心自化）；3.三方四正主星庙陷组合；4.关键人生突破点。"
            AnalysisType.BAZI_DESTINY ->
                "请重点运用「子平八字命理」进行深度剖析，涵盖：1.日主旺衰与月令提纲；2.四柱十神组合与格局成败；3.藏干透出与纳音参考；4.喜用神调候与行业、方位、色彩等现代生活建议；5.当前大运与下一大运演变。"
            AnalysisType.ANNUAL_FORTUNE ->
                "请聚焦「${targetYear}年流年运势精测」，结合流年干支、流年命宫星曜、流年四化与原局及大限四化的叠宫引动，逐项预测${targetYear}年的事业、财运、情感、健康、上半年与下半年关键时间节点及实操建议。"
            AnalysisType.DECADE_FORTUNE ->
                "请聚焦「十年大限与大运交接推演」，重点分析当前紫微大限宫位及大限四化飞星，结合八字当前大运干支与十神，阐述未来5-10年的核心赛道、财富积累节奏、潜在风险与战略布局。"
        }

        return buildString {
            appendLine("命主信息：$profileName ｜ ${gender.label} ｜ 目标推演年份：${targetYear}年")
            appendLine()
            appendLine(baZiChart.toPromptSummary(targetYear, birthYear))
            appendLine(ziWeiChart.toPromptSummary())
            appendLine("分析任务：$focusInstruction")
            if (customQuestion.isNotBlank()) {
                appendLine("命主特别关注的提问：$customQuestion")
            }
            appendLine("请输出详尽、结构清晰的中文命理报告（约650-950字）。")
        }
    }
}
