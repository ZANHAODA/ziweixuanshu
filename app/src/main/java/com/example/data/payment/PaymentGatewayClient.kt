package com.example.data.payment

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.PaymentMethod
import com.example.data.model.PricingCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface CreateOrderOutcome {
    data class ReadyToPay(
        val orderNo: String,
        val method: PaymentMethod,
        val amountYuan: String,
        val paySchemeUrl: String?,
        val h5PayUrl: String?,
    ) : CreateOrderOutcome

    data class GatewayNotConfigured(val message: String) : CreateOrderOutcome
    data class Failed(val message: String) : CreateOrderOutcome
}

sealed interface OrderVerificationOutcome {
    data class Paid(val orderNo: String) : OrderVerificationOutcome
    data class Pending(val message: String) : OrderVerificationOutcome
    data class Failed(val message: String) : OrderVerificationOutcome
}

/**
 * Communicates with the merchant's backend payment server for WeChat Pay & Alipay checkout.
 * Money flows directly to the merchant's server-configured WeChat Pay / Alipay / bank settlement account.
 */
class PaymentGatewayClient(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val isConfigured: Boolean
        get() = BuildConfig.PAYMENT_API_BASE_URL.trim().startsWith("http", ignoreCase = true)

    private val api: PaymentGatewayApi? by lazy {
        val rawBaseUrl = BuildConfig.PAYMENT_API_BASE_URL.trim()
        if (!rawBaseUrl.startsWith("http", ignoreCase = true)) {
            null
        } else {
            val normalizedUrl = if (rawBaseUrl.endsWith("/")) rawBaseUrl else "$rawBaseUrl/"
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
            Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(PaymentGatewayApi::class.java)
        }
    }

    private fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    suspend fun fetchPricingCatalog(): PricingCatalog = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext PricingCatalog()
        runCatching {
            val res = service.getProductPricing()
            val singleFen = res.singleReadingAmountFen.coerceAtLeast(1)
            val vipFen = res.vipUnlockAmountFen.coerceAtLeast(1)
            PricingCatalog(
                singleReadingPriceYuan = formatFenToYuan(singleFen),
                singleReadingAmountFen = singleFen,
                vipUnlockPriceYuan = formatFenToYuan(vipFen),
                vipUnlockAmountFen = vipFen,
            )
        }.getOrDefault(PricingCatalog())
    }

    suspend fun createOrder(
        unlockKey: String,
        productTitle: String,
        amountFen: Int,
        method: PaymentMethod,
    ): CreateOrderOutcome = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext CreateOrderOutcome.GatewayNotConfigured(
            "商户支付服务暂未接入。请由服务端后台配置微信/支付宝商户结算接口，并在应用构建配置中填写 PAYMENT_API_BASE_URL 后即可正式发起收款。"
        )
        try {
            val response = service.createOrder(
                CreatePaymentOrderRequest(
                    deviceId = getOrCreateDeviceId(),
                    unlockKey = unlockKey,
                    productTitle = productTitle,
                    amountFen = amountFen,
                    channel = method.apiCode,
                )
            )
            if (response.paySchemeUrl.isNullOrBlank() && response.h5PayUrl.isNullOrBlank()) {
                CreateOrderOutcome.Failed("服务端未返回有效的支付拉起链接，请稍后重试")
            } else {
                CreateOrderOutcome.ReadyToPay(
                    orderNo = response.orderNo,
                    method = method,
                    amountYuan = formatFenToYuan(response.amountFen),
                    paySchemeUrl = response.paySchemeUrl,
                    h5PayUrl = response.h5PayUrl,
                )
            }
        } catch (e: Exception) {
            CreateOrderOutcome.Failed("创建支付订单失败：${e.localizedMessage ?: "请检查网络连接"}")
        }
    }

    suspend fun verifyOrderPaid(orderNo: String): OrderVerificationOutcome = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext OrderVerificationOutcome.Failed("支付服务未配置")
        try {
            val res = service.queryOrderStatus(orderNo)
            when (res.status.uppercase(Locale.US)) {
                "PAID", "SUCCESS" -> OrderVerificationOutcome.Paid(res.orderNo)
                "PENDING", "WAIT_PAY", "NOTPAY" -> OrderVerificationOutcome.Pending(
                    res.message ?: "订单尚未完成支付，如已付款请等待数秒后再次点击刷新"
                )
                "CLOSED", "CANCELLED" -> OrderVerificationOutcome.Failed("该笔订单已取消或超时关闭，请重新发起支付")
                else -> OrderVerificationOutcome.Failed(res.message ?: "支付未成功，请重试")
            }
        } catch (e: Exception) {
            OrderVerificationOutcome.Failed("查询支付结果失败：${e.localizedMessage ?: "请检查网络"}")
        }
    }

    private fun formatFenToYuan(fen: Int): String =
        String.format(Locale.CHINA, "%.2f", fen / 100.0)

    private companion object {
        const val PREFS_NAME = "ziwei_client_device_prefs"
        const val KEY_DEVICE_ID = "client_device_id"
    }
}
