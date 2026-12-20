package com.example.data.payment

import com.squareup.moshi.Json
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Merchant Backend Payment Gateway API contract.
 *
 * The merchant manages WeChat Pay / Alipay merchant credentials, collection QR codes,
 * bank settlement accounts, and product prices exclusively on the backend server.
 * The Android client never stores or displays merchant management controls.
 *
 * Expected Backend Endpoints (under BuildConfig.PAYMENT_API_BASE_URL):
 * 1. GET  /api/v1/payment/products
 *    -> Returns live product pricing configured by the merchant.
 * 2. POST /api/v1/payment/orders
 *    -> Creates a signed WeChat Pay / Alipay order on the server and returns a
 *       deep-link scheme URL (weixin://... or alipays://...) or HTTPS cashier URL.
 * 3. GET  /api/v1/payment/orders/{orderNo}/status
 *    -> Returns authoritative server-verified settlement status ("PENDING", "PAID", "CLOSED", "FAILED").
 */
interface PaymentGatewayApi {

    @GET("api/v1/payment/products")
    suspend fun getProductPricing(): ProductPricingResponse

    @POST("api/v1/payment/orders")
    suspend fun createOrder(
        @Body request: CreatePaymentOrderRequest,
    ): CreatePaymentOrderResponse

    @GET("api/v1/payment/orders/{orderNo}/status")
    suspend fun queryOrderStatus(
        @Path("orderNo") orderNo: String,
    ): PaymentOrderStatusResponse
}

data class ProductPricingResponse(
    @Json(name = "singleReadingAmountFen") val singleReadingAmountFen: Int = 1990,
    @Json(name = "vipUnlockAmountFen") val vipUnlockAmountFen: Int = 6800,
)

data class CreatePaymentOrderRequest(
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "unlockKey") val unlockKey: String,
    @Json(name = "productTitle") val productTitle: String,
    @Json(name = "amountFen") val amountFen: Int,
    @Json(name = "channel") val channel: String, // "WECHAT" or "ALIPAY"
)

data class CreatePaymentOrderResponse(
    @Json(name = "orderNo") val orderNo: String,
    @Json(name = "channel") val channel: String,
    @Json(name = "amountFen") val amountFen: Int,
    @Json(name = "paySchemeUrl") val paySchemeUrl: String? = null,
    @Json(name = "h5PayUrl") val h5PayUrl: String? = null,
    @Json(name = "expireSeconds") val expireSeconds: Int = 900,
)

data class PaymentOrderStatusResponse(
    @Json(name = "orderNo") val orderNo: String,
    @Json(name = "status") val status: String, // "PENDING", "PAID", "CLOSED", "FAILED"
    @Json(name = "paidAt") val paidAt: Long? = null,
    @Json(name = "message") val message: String? = null,
)
