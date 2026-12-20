package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.PaymentMethod
import com.example.data.model.PricingCatalog
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.CheckoutUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val WeChatGreen = Color(0xFF07C160)
private val AlipayBlue = Color(0xFF1677FF)
private const val MERCHANT_ALIPAY_PHONE = "17600483267"
private const val ALIPAY_SCAN_SCHEME = "alipays://platformapi/startapp?saId=10000007"
private const val ALIPAY_TRANSFER_SCHEME = "alipays://platformapi/startapp?appId=20000116"

@Composable
fun PaymentPaywallDialog(
    productTitle: String,
    pricingCatalog: PricingCatalog,
    checkoutState: CheckoutUiState,
    defaultVipSelected: Boolean = false,
    onDismiss: () -> Unit,
    onInitiatePayment: (method: PaymentMethod, isVipPlan: Boolean) -> Unit,
    onVerifyOrderPaid: (orderNo: String, method: PaymentMethod, isVipPlan: Boolean) -> Unit,
    onConfirmDirectPayment: (orderNo: String, method: PaymentMethod, isVipPlan: Boolean, payerNote: String) -> Unit,
    onSwitchDirectMethod: (PaymentMethod) -> Unit,
    onNotifyMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val astroColors = LocalAstroColors.current

    var selectedMethod by remember { mutableStateOf(PaymentMethod.ALIPAY) }
    var isVipPlan by remember(defaultVipSelected) { mutableStateOf(defaultVipSelected) }
    var payerNote by remember { mutableStateOf("") }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var launchedOrderNo by remember { mutableStateOf<String?>(null) }

    val activeMethod = when (checkoutState) {
        is CheckoutUiState.DirectCollectionPay -> checkoutState.method
        is CheckoutUiState.AwaitingPayment -> checkoutState.method
        else -> selectedMethod
    }
    val brandAccent = if (activeMethod == PaymentMethod.WECHAT) WeChatGreen else AlipayBlue
    val activePriceYuan = if (isVipPlan) {
        pricingCatalog.vipUnlockPriceYuan
    } else {
        pricingCatalog.singleReadingPriceYuan
    }

    // Automatically launch external payment app when backend gateway returns a scheme/H5 URL
    LaunchedEffect(checkoutState) {
        if (checkoutState is CheckoutUiState.AwaitingPayment && launchedOrderNo != checkoutState.orderNo) {
            launchedOrderNo = checkoutState.orderNo
            val opened = launchExternalPayment(
                context = context,
                schemeUrl = checkoutState.paySchemeUrl,
                h5Url = checkoutState.h5PayUrl,
            )
            if (!opened) {
                onNotifyMessage("未能自动拉起${checkoutState.method.zhName}，请确认已安装客户端或点击重试")
            }
        }
    }

    val isLockedStep = checkoutState is CheckoutUiState.AwaitingPayment ||
        checkoutState is CheckoutUiState.DirectCollectionPay ||
        checkoutState is CheckoutUiState.CreatingOrder ||
        checkoutState is CheckoutUiState.Verifying

    Dialog(
        onDismissRequest = {
            if (checkoutState !is CheckoutUiState.CreatingOrder && checkoutState !is CheckoutUiState.Verifying) {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, astroColors.goldAccent.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .padding(vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (checkoutState is CheckoutUiState.DirectCollectionPay) {
                                "${checkoutState.method.zhName} · 付款直达"
                            } else {
                                "收银台 · 确认订单"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = productTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = checkoutState !is CheckoutUiState.CreatingOrder && checkoutState !is CheckoutUiState.Verifying,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (checkoutState is CheckoutUiState.DirectCollectionPay) {
                    // Direct Payment Step targeting owner's Alipay QR code & account 17600483267
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "请准确支付 ¥${checkoutState.amountYuan}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "订单号：${checkoutState.orderNo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (checkoutState.method == PaymentMethod.ALIPAY) {
                                // Bundled Official Alipay Collection QR Code
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .padding(6.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_alipay_collection_qr),
                                        contentDescription = "官方支付宝收款码",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth(0.76f)
                                            .height(276.dp),
                                    )
                                }

                                // Primary One-Tap Alipay Action: Save QR + Launch Alipay Scan immediately
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val saved = saveAlipayQrToGallery(context)
                                            val opened = launchExternalPayment(
                                                context = context,
                                                schemeUrl = ALIPAY_SCAN_SCHEME,
                                                h5Url = "alipays://",
                                            )
                                            val tip = when {
                                                saved && opened -> "收款码已存相册，请在支付宝扫一扫点「相册」选第一张完成付款"
                                                opened -> "已打开支付宝扫一扫，请扫描收款码或复制下方账号转账"
                                                saved -> "收款码已存相册，请打开支付宝扫一扫选择相册中第一张收款码付款"
                                                else -> "请截图保存收款码，打开支付宝扫一扫完成付款"
                                            }
                                            onNotifyMessage(tip)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AlipayBlue,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_and_open_alipay_scan_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "保存收款码并打开支付宝扫一扫",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }

                                // Secondary One-Tap Alipay Transfer Action: Copy phone 17600483267 + Open Alipay Transfer
                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(context, "支付宝收款账号", MERCHANT_ALIPAY_PHONE)
                                        val opened = launchExternalPayment(
                                            context = context,
                                            schemeUrl = ALIPAY_TRANSFER_SCHEME,
                                            h5Url = "alipays://",
                                        )
                                        onNotifyMessage(
                                            if (opened) {
                                                "已复制收款账号 $MERCHANT_ALIPAY_PHONE，请在支付宝粘贴转账 ¥${checkoutState.amountYuan}"
                                            } else {
                                                "已复制支付宝账号 $MERCHANT_ALIPAY_PHONE，请打开支付宝搜索该手机号转账"
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("copy_and_open_alipay_transfer_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("复制账号并打开支付宝转账")
                                }

                                Text(
                                    text = "付款指引：① 点击上方按钮自动保存收款码并打开支付宝扫一扫，点右上角「相册」选第一张即可直接付款；② 或复制下方手机号在支付宝转账。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                // WeChat Direct Transfer via Owner Phone
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, WeChatGreen.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "请复制下方收款手机号在微信转账付款，或切换支付宝直接扫码付款（推荐）",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(context, "微信收款手机号", MERCHANT_ALIPAY_PHONE)
                                                val opened = launchExternalPayment(
                                                    context = context,
                                                    schemeUrl = "weixin://",
                                                    h5Url = null,
                                                )
                                                onNotifyMessage(
                                                    if (opened) {
                                                        "已复制手机号 $MERCHANT_ALIPAY_PHONE，请在微信完成转账"
                                                    } else {
                                                        "已复制手机号 $MERCHANT_ALIPAY_PHONE，请打开微信转账"
                                                    }
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("open_wechat_app_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("复制手机号并打开微信")
                                        }
                                        TextButton(
                                            onClick = {
                                                selectedMethod = PaymentMethod.ALIPAY
                                                onSwitchDirectMethod(PaymentMethod.ALIPAY)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text("切换至支付宝扫码支付（推荐）", color = AlipayBlue)
                                        }
                                    }
                                }
                            }

                            // Dedicated Alipay / WeChat Collection Phone Copy Card
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, astroColors.subtleBorder),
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
                                            text = "官方${checkoutState.method.shortTag}收款账号",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = MERCHANT_ALIPAY_PHONE,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, "收款账号", MERCHANT_ALIPAY_PHONE)
                                            onNotifyMessage("已复制收款账号：$MERCHANT_ALIPAY_PHONE")
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("copy_collection_phone_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "复制收款账号",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("复制")
                                    }
                                }
                            }
                        }
                    }

                    // Require payment receipt suffix (last 4-6 digits from Alipay/WeChat bill)
                    OutlinedTextField(
                        value = payerNote,
                        onValueChange = {
                            if (it.length <= 32) {
                                payerNote = it
                                receiptError = null
                            }
                        },
                        label = { Text("付款账单单号后4位（必填核验）*") },
                        placeholder = { Text("付款后在${checkoutState.method.shortTag}账单查看并填入后4~6位") },
                        singleLine = true,
                        isError = receiptError != null,
                        supportingText = receiptError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_payment_note_input"),
                    )

                    Button(
                        onClick = {
                            val trimmed = payerNote.trim()
                            if (trimmed.length < 4) {
                                receiptError = "请先完成付款，并填入${checkoutState.method.shortTag}账单单号后4位以便核对到账"
                                return@Button
                            }
                            onConfirmDirectPayment(
                                checkoutState.orderNo,
                                checkoutState.method,
                                checkoutState.isVipPlan,
                                trimmed,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brandAccent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_direct_payment_unlock_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "已向账号付款 ¥${checkoutState.amountYuan}，立即解锁",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else {
                    // Step 1: Standard Consumer Checkout Order & Payment Channel Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PlanOptionCard(
                            title = "单次专家解析",
                            subtitle = "解锁本篇完整详批",
                            price = pricingCatalog.singleReadingPriceYuan,
                            badge = null,
                            selected = !isVipPlan,
                            enabled = !isLockedStep,
                            onClick = { isVipPlan = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paywall_plan_single"),
                        )
                        PlanOptionCard(
                            title = "全功能永久版",
                            subtitle = "畅读全部专家解析",
                            price = pricingCatalog.vipUnlockPriceYuan,
                            badge = "超值推荐",
                            selected = isVipPlan,
                            enabled = !isLockedStep,
                            onClick = { isVipPlan = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paywall_plan_vip"),
                        )
                    }

                    HorizontalDivider(color = astroColors.subtleBorder)

                    Text(
                        text = "选择支付方式",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentMethodRow(
                            title = "支付宝支付",
                            subtitle = "官方推荐 · 一键保存收款码/直达支付宝付款",
                            accent = AlipayBlue,
                            icon = Icons.Rounded.AccountBalanceWallet,
                            selected = selectedMethod == PaymentMethod.ALIPAY,
                            enabled = !isLockedStep,
                            onClick = { selectedMethod = PaymentMethod.ALIPAY },
                            modifier = Modifier.testTag("paywall_channel_alipay"),
                        )
                        PaymentMethodRow(
                            title = "微信支付",
                            subtitle = "支持微信手机号转账付款",
                            accent = WeChatGreen,
                            icon = Icons.Rounded.Payments,
                            selected = selectedMethod == PaymentMethod.WECHAT,
                            enabled = !isLockedStep,
                            onClick = { selectedMethod = PaymentMethod.WECHAT },
                            modifier = Modifier.testTag("paywall_channel_wechat"),
                        )
                    }

                    // Server Gateway States (when PAYMENT_API_BASE_URL is configured)
                    when (checkoutState) {
                        is CheckoutUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = checkoutState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }

                        is CheckoutUiState.AwaitingPayment -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, brandAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "已发起${checkoutState.method.zhName}（¥${checkoutState.amountYuan}）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "订单号：${checkoutState.orderNo}\n请在跳转的${checkoutState.method.zhName}页面完成付款，返回本应用后点击下方按钮确认解锁。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    checkoutState.statusHint?.let { hint ->
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val opened = launchExternalPayment(
                                                context = context,
                                                schemeUrl = checkoutState.paySchemeUrl,
                                                h5Url = checkoutState.h5PayUrl,
                                            )
                                            if (!opened) {
                                                onNotifyMessage("未能拉起${checkoutState.method.zhName}，请检查客户端安装状态")
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("relaunch_payment_app_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("重新拉起${checkoutState.method.zhName}")
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }

                    // Primary CTA
                    when (checkoutState) {
                        is CheckoutUiState.CreatingOrder -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在创建支付订单…")
                            }
                        }

                        is CheckoutUiState.Verifying -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在核验支付结果…")
                            }
                        }

                        is CheckoutUiState.AwaitingPayment -> {
                            Button(
                                onClick = {
                                    onVerifyOrderPaid(
                                        checkoutState.orderNo,
                                        checkoutState.method,
                                        checkoutState.isVipPlan,
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brandAccent,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("verify_payment_status_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "我已完成支付，刷新解锁结果",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        else -> {
                            Button(
                                onClick = { onInitiatePayment(selectedMethod, isVipPlan) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brandAccent,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("confirm_payment_button"),
                            ) {
                                Text(
                                    text = "${selectedMethod.zhName} ¥$activePriceYuan",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                // Security Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "安全交易保障 · 付款成功后立即解锁完整专家解析",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private suspend fun saveAlipayQrToGallery(context: Context): Boolean = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
    runCatching {
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_alipay_collection_qr)
            ?: return@runCatching false
        val fileName = "ziwei_alipay_qr_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ZiWeiXuanShu")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: run {
                bitmap.recycle()
                return@runCatching false
            }
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    }.getOrDefault(false)
}

private fun launchExternalPayment(
    context: Context,
    schemeUrl: String?,
    h5Url: String?,
): Boolean {
    val candidates = listOfNotNull(
        schemeUrl?.takeIf { it.isNotBlank() },
        h5Url?.takeIf { it.isNotBlank() },
    )
    for (url in candidates) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Try next fallback URL
        } catch (_: Exception) {
            // Continue to next candidate
        }
    }
    return false
}

@Composable
private fun PlanOptionCard(
    title: String,
    subtitle: String,
    price: String,
    badge: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val astroColors = LocalAstroColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) astroColors.goldAccent else astroColors.subtleBorder,
        ),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = "¥$price",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaymentMethodRow(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.2f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "已选择$title" else "选择$title",
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
