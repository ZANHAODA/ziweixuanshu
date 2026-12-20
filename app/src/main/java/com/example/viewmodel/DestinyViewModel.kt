package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AnnualFortuneForecast
import com.example.ai.DestinyAiService
import com.example.data.model.AnalysisRecord
import com.example.data.model.AnalysisType
import com.example.data.model.BirthProfile
import com.example.data.model.Gender
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentOrder
import com.example.data.model.PricingCatalog
import com.example.data.payment.CreateOrderOutcome
import com.example.data.payment.OrderVerificationOutcome
import com.example.data.payment.PaymentGatewayClient
import com.example.data.repository.DestinyRepository
import com.example.engine.BaZiCalculator
import com.example.engine.BaZiChart
import com.example.engine.ZiWeiCalculator
import com.example.engine.ZiWeiChart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FlyDisplayMode(val label: String) {
    PALACE_FLY("宫干飞星"),
    BIRTH_SIHUA("生年四化"),
    DAXIAN_SIHUA("大限四化"),
    LIUNIAN_SIHUA("流年四化"),
}

data class ActiveBirthInput(
    val profileId: String = "",
    val name: String = "默认命例",
    val gender: Gender = Gender.MALE,
    val year: Int = 1995,
    val month: Int = 8,
    val day: Int = 18,
    val hour: Int = 10,
    val minute: Int = 30,
    val birthPlace: String = "北京",
    val notes: String = "",
) {
    fun chartSignature(): String = "${gender.name}_${year}_${month}_${day}_${hour}"
}

sealed interface CloudListState<out T> {
    data object Loading : CloudListState<Nothing>
    data class Success<T>(val items: List<T>) : CloudListState<T>
    data class Error(val message: String) : CloudListState<Nothing>
}

sealed interface AiReadingState {
    data object Idle : AiReadingState
    data object Loading : AiReadingState
    data class Streaming(val type: AnalysisType, val text: String) : AiReadingState
    data class Success(val type: AnalysisType, val text: String, val savedToLocal: Boolean = false) : AiReadingState
    data class Error(val message: String) : AiReadingState
}

sealed interface FortuneScoreState {
    data object Idle : FortuneScoreState
    data object Loading : FortuneScoreState
    data class Success(val forecast: AnnualFortuneForecast) : FortuneScoreState
    data class Error(val message: String) : FortuneScoreState
}

data class PaywallRequest(
    val unlockKey: String,
    val productTitle: String,
    val defaultVipSelected: Boolean = false,
)

sealed interface CheckoutUiState {
    data object Idle : CheckoutUiState
    data object CreatingOrder : CheckoutUiState
    data class AwaitingPayment(
        val orderNo: String,
        val method: PaymentMethod,
        val isVipPlan: Boolean,
        val amountYuan: String,
        val paySchemeUrl: String?,
        val h5PayUrl: String?,
        val statusHint: String? = null,
    ) : CheckoutUiState

    data class DirectCollectionPay(
        val orderNo: String,
        val method: PaymentMethod,
        val isVipPlan: Boolean,
        val amountYuan: String,
    ) : CheckoutUiState

    data object Verifying : CheckoutUiState
    data class Error(val message: String) : CheckoutUiState
}

class DestinyViewModel(
    private val repository: DestinyRepository,
    private val paymentGateway: PaymentGatewayClient,
    private val aiService: DestinyAiService,
) : ViewModel() {

    private val _activeInput = MutableStateFlow(ActiveBirthInput())
    val activeInput: StateFlow<ActiveBirthInput> = _activeInput.asStateFlow()

    private val _hasGeneratedChart = MutableStateFlow(false)
    val hasGeneratedChart: StateFlow<Boolean> = _hasGeneratedChart.asStateFlow()

    private val _targetYear = MutableStateFlow(2026)
    val targetYear: StateFlow<Int> = _targetYear.asStateFlow()

    private val _selectedPalaceBranch = MutableStateFlow<Int?>(null)
    val selectedPalaceBranch: StateFlow<Int?> = _selectedPalaceBranch.asStateFlow()

    private val _flyDisplayMode = MutableStateFlow(FlyDisplayMode.PALACE_FLY)
    val flyDisplayMode: StateFlow<FlyDisplayMode> = _flyDisplayMode.asStateFlow()

    private val _showSanFangLines = MutableStateFlow(true)
    val showSanFangLines: StateFlow<Boolean> = _showSanFangLines.asStateFlow()

    private val _selectedAnalysisType = MutableStateFlow(AnalysisType.COMPREHENSIVE)
    val selectedAnalysisType: StateFlow<AnalysisType> = _selectedAnalysisType.asStateFlow()

    private val _aiReadingState = MutableStateFlow<AiReadingState>(AiReadingState.Idle)
    val aiReadingState: StateFlow<AiReadingState> = _aiReadingState.asStateFlow()

    private val _fortuneScoreState = MutableStateFlow<FortuneScoreState>(FortuneScoreState.Idle)
    val fortuneScoreState: StateFlow<FortuneScoreState> = _fortuneScoreState.asStateFlow()

    private val _pricingCatalog = MutableStateFlow(PricingCatalog())
    val pricingCatalog: StateFlow<PricingCatalog> = _pricingCatalog.asStateFlow()

    private val _checkoutUiState = MutableStateFlow<CheckoutUiState>(CheckoutUiState.Idle)
    val checkoutUiState: StateFlow<CheckoutUiState> = _checkoutUiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var readingJob: Job? = null
    private var fortuneJob: Job? = null

    init {
        if (paymentGateway.isConfigured) {
            viewModelScope.launch {
                _pricingCatalog.value = paymentGateway.fetchPricingCatalog()
            }
        }
    }

    val profilesState: StateFlow<CloudListState<BirthProfile>> = repository.observeBirthProfiles()
        .map<List<BirthProfile>, CloudListState<BirthProfile>> { list ->
            CloudListState.Success(list)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local birth profiles", error)
            emit(CloudListState.Error(error.message ?: "无法读取本地命例档案"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudListState.Loading,
        )

    val analysisRecordsState: StateFlow<CloudListState<AnalysisRecord>> = repository.observeAnalysisRecords()
        .map<List<AnalysisRecord>, CloudListState<AnalysisRecord>> { CloudListState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local analysis records", error)
            emit(CloudListState.Error(error.message ?: "无法读取历史解析记录"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudListState.Loading,
        )

    val unlockedKeys: StateFlow<Set<String>> = repository.observeUnlockedKeys()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing unlocked keys", error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet(),
        )

    val paymentOrders: StateFlow<List<PaymentOrder>> = repository.observePaymentOrders()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val baZiChart: StateFlow<BaZiChart> = _activeInput
        .map { input ->
            BaZiCalculator.calculate(
                year = input.year,
                month = input.month,
                day = input.day,
                hour = input.hour,
                gender = input.gender,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = BaZiCalculator.calculate(1995, 8, 18, 10, Gender.MALE),
        )

    val ziWeiChart: StateFlow<ZiWeiChart> = combine(_activeInput, _targetYear) { input, year ->
        ZiWeiCalculator.calculate(
            year = input.year,
            month = input.month,
            day = input.day,
            hour = input.hour,
            gender = input.gender,
            targetYear = year,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ZiWeiCalculator.calculate(1995, 8, 18, 10, Gender.MALE, 2026),
    )

    fun readingUnlockKey(
        input: ActiveBirthInput = _activeInput.value,
        type: AnalysisType = _selectedAnalysisType.value,
        year: Int = _targetYear.value,
    ): String = "READING_${input.chartSignature()}_${type.name}_$year"

    fun fortuneUnlockKey(
        input: ActiveBirthInput = _activeInput.value,
        year: Int = _targetYear.value,
    ): String = "FORTUNE_${input.chartSignature()}_$year"

    fun isKeyUnlocked(
        unlockKey: String,
        keys: Set<String> = unlockedKeys.value,
    ): Boolean = keys.contains(VIP_UNLOCK_KEY) || keys.contains(unlockKey)

    private fun selectProfileInternal(profile: BirthProfile) {
        _activeInput.value = ActiveBirthInput(
            profileId = profile.id,
            name = profile.name,
            gender = profile.resolvedGender(),
            year = profile.birthYear.toInt(),
            month = profile.birthMonth.toInt(),
            day = profile.birthDay.toInt(),
            hour = profile.birthHour.toInt(),
            minute = profile.birthMinute.toInt(),
            birthPlace = profile.birthPlace,
            notes = profile.notes,
        )
        _selectedPalaceBranch.value = null
    }

    fun selectProfile(profile: BirthProfile) {
        selectProfileInternal(profile)
        _hasGeneratedChart.value = true
        _aiReadingState.value = AiReadingState.Idle
        _fortuneScoreState.value = FortuneScoreState.Idle
        _snackbarMessage.value = "已载入「${profile.name}」的排盘详情"
    }

    fun submitBirthInputAndChart(
        name: String,
        gender: Gender,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        saveToProfiles: Boolean,
    ) {
        val cleanName = name.trim().ifBlank { "本人命盘" }
        _activeInput.value = ActiveBirthInput(
            profileId = "",
            name = cleanName,
            gender = gender,
            year = year,
            month = month,
            day = day,
            hour = hour,
            minute = minute,
        )
        _selectedPalaceBranch.value = null
        _aiReadingState.value = AiReadingState.Idle
        _fortuneScoreState.value = FortuneScoreState.Idle
        _hasGeneratedChart.value = true

        if (saveToProfiles) {
            viewModelScope.launch {
                repository.createBirthProfile(
                    name = cleanName,
                    gender = gender,
                    birthYear = year,
                    birthMonth = month,
                    birthDay = day,
                    birthHour = hour,
                    birthMinute = minute,
                    birthPlace = "",
                    notes = "",
                ).onSuccess { newId ->
                    val current = _activeInput.value
                    if (current.name == cleanName && current.year == year && current.month == month && current.day == day && current.hour == hour) {
                        _activeInput.value = current.copy(profileId = newId)
                    }
                }
            }
        }
    }

    fun returnToBirthInput() {
        _hasGeneratedChart.value = false
    }

    fun updateTargetYear(year: Int) {
        val clamped = year.coerceIn(1920, 2080)
        if (_targetYear.value != clamped) {
            _targetYear.value = clamped
            _fortuneScoreState.value = FortuneScoreState.Idle
        }
    }

    fun selectPalace(branchIndex: Int) {
        val current = _selectedPalaceBranch.value
        _selectedPalaceBranch.value = if (current == branchIndex) null else branchIndex
        if (_flyDisplayMode.value != FlyDisplayMode.PALACE_FLY) {
            _flyDisplayMode.value = FlyDisplayMode.PALACE_FLY
        }
    }

    fun setFlyDisplayMode(mode: FlyDisplayMode) {
        _flyDisplayMode.value = mode
        if (mode == FlyDisplayMode.DAXIAN_SIHUA) {
            _selectedPalaceBranch.value = ziWeiChart.value.activeDaXianBranchIndex
        } else if (mode == FlyDisplayMode.LIUNIAN_SIHUA) {
            _selectedPalaceBranch.value = ziWeiChart.value.liuNianBranchIndex
        }
    }

    fun toggleSanFangLines() {
        _showSanFangLines.value = !_showSanFangLines.value
    }

    fun selectAnalysisType(type: AnalysisType) {
        _selectedAnalysisType.value = type
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun resetCheckoutState() {
        _checkoutUiState.value = CheckoutUiState.Idle
    }

    fun saveBirthProfile(
        existingId: String?,
        name: String,
        gender: Gender,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        birthPlace: String,
        notes: String,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            if (existingId.isNullOrBlank()) {
                val result = repository.createBirthProfile(
                    name = name,
                    gender = gender,
                    birthYear = year,
                    birthMonth = month,
                    birthDay = day,
                    birthHour = hour,
                    birthMinute = minute,
                    birthPlace = birthPlace,
                    notes = notes,
                )
                result.onSuccess { newId ->
                    _activeInput.value = ActiveBirthInput(
                        profileId = newId,
                        name = name.trim(),
                        gender = gender,
                        year = year,
                        month = month,
                        day = day,
                        hour = hour,
                        minute = minute,
                        birthPlace = birthPlace.trim(),
                        notes = notes.trim(),
                    )
                    _hasGeneratedChart.value = true
                    _selectedPalaceBranch.value = null
                    _aiReadingState.value = AiReadingState.Idle
                    _fortuneScoreState.value = FortuneScoreState.Idle
                    _snackbarMessage.value = "命例「${name.trim()}」已排盘并保存至本机"
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "保存命例失败"
                }
            } else {
                val result = repository.updateBirthProfile(
                    profileId = existingId,
                    name = name,
                    gender = gender,
                    birthYear = year,
                    birthMonth = month,
                    birthDay = day,
                    birthHour = hour,
                    birthMinute = minute,
                    birthPlace = birthPlace,
                    notes = notes,
                )
                result.onSuccess {
                    if (_activeInput.value.profileId == existingId) {
                        _activeInput.value = ActiveBirthInput(
                            profileId = existingId,
                            name = name.trim(),
                            gender = gender,
                            year = year,
                            month = month,
                            day = day,
                            hour = hour,
                            minute = minute,
                            birthPlace = birthPlace.trim(),
                            notes = notes.trim(),
                        )
                    }
                    _snackbarMessage.value = "命例「${name.trim()}」已更新"
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "更新命例失败"
                }
            }
        }
    }

    fun deleteBirthProfile(profile: BirthProfile) {
        viewModelScope.launch {
            repository.deleteBirthProfile(profile.id)
                .onSuccess {
                    _snackbarMessage.value = "已删除命例「${profile.name}」"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "删除命例失败"
                }
        }
    }

    fun generateDetailedAnalysis(
        analysisType: AnalysisType = _selectedAnalysisType.value,
        customQuestion: String = "",
    ) {
        readingJob?.cancel()
        _selectedAnalysisType.value = analysisType
        val input = _activeInput.value
        val bz = baZiChart.value
        val zw = ziWeiChart.value
        val year = _targetYear.value

        readingJob = viewModelScope.launch {
            _aiReadingState.value = AiReadingState.Loading
            try {
                val fullText = aiService.streamChartAnalysis(
                    profileName = input.name,
                    gender = input.gender,
                    birthYear = input.year,
                    baZiChart = bz,
                    ziWeiChart = zw,
                    analysisType = analysisType,
                    targetYear = year,
                    customQuestion = customQuestion,
                    onChunk = { accumulated ->
                        _aiReadingState.value = AiReadingState.Streaming(analysisType, accumulated)
                    },
                )
                if (fullText.isNotBlank()) {
                    _aiReadingState.value = AiReadingState.Success(analysisType, fullText, savedToLocal = false)
                } else {
                    _aiReadingState.value = AiReadingState.Error("未能生成命盘解析，请稍后重试")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _aiReadingState.value = AiReadingState.Error("推演响应超时，请稍后点击重试")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rootCause = generateSequence<Throwable>(e) { it.cause }.lastOrNull()
                Log.e(
                    TAG,
                    "AI analysis failed (${e::class.simpleName}, rootCause=${rootCause?.javaClass?.simpleName}: ${rootCause?.message})",
                    e
                )
                val detail = rootCause?.localizedMessage?.takeIf { it.isNotBlank() && it != e.localizedMessage }
                    ?: e.localizedMessage
                    ?: "命盘解析请求失败，请检查网络或稍后重试"
                _aiReadingState.value = AiReadingState.Error("推演失败：$detail")
            }
        }
    }

    fun generateAnnualFortuneForecast() {
        fortuneJob?.cancel()
        val input = _activeInput.value
        val bz = baZiChart.value
        val zw = ziWeiChart.value
        val year = _targetYear.value

        fortuneJob = viewModelScope.launch {
            _fortuneScoreState.value = FortuneScoreState.Loading
            try {
                val forecast = aiService.generateAnnualFortune(
                    profileName = input.name,
                    gender = input.gender,
                    birthYear = input.year,
                    baZiChart = bz,
                    ziWeiChart = zw,
                    targetYear = year,
                )
                _fortuneScoreState.value = FortuneScoreState.Success(forecast)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Annual fortune forecast timed out", e)
                _fortuneScoreState.value = FortuneScoreState.Error("流年运势测算超时，请重试")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rootCause = generateSequence<Throwable>(e) { it.cause }.lastOrNull()
                Log.e(
                    TAG,
                    "Annual fortune forecast failed (${e::class.simpleName}, rootCause=${rootCause?.javaClass?.simpleName}: ${rootCause?.message})",
                    e
                )
                val detail = rootCause?.localizedMessage?.takeIf { it.isNotBlank() && it != e.localizedMessage }
                    ?: e.localizedMessage
                    ?: "流年运势测算失败，请重试"
                _fortuneScoreState.value = FortuneScoreState.Error("测算失败：$detail")
            }
        }
    }

    fun saveCurrentReadingToLocal() {
        val current = _aiReadingState.value as? AiReadingState.Success ?: return
        if (current.savedToLocal) return
        val input = _activeInput.value
        val summaryLine = current.text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.length > 8 }
            ?.take(120)
            ?: current.type.title

        viewModelScope.launch {
            repository.saveAnalysisRecord(
                profileId = input.profileId.ifBlank { "quick_chart" },
                profileName = input.name,
                analysisType = current.type,
                targetYear = _targetYear.value,
                summary = summaryLine,
                content = current.text,
            ).onSuccess {
                _aiReadingState.value = current.copy(savedToLocal = true)
                _snackbarMessage.value = "深度解析报告已收藏至本机"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "收藏报告失败"
            }
        }
    }

    fun deleteAnalysisRecord(record: AnalysisRecord) {
        viewModelScope.launch {
            repository.deleteAnalysisRecord(record.id)
                .onSuccess { _snackbarMessage.value = "已删除该条解析记录" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "删除失败" }
        }
    }

    fun initiatePaymentOrder(
        method: PaymentMethod,
        isVipPlan: Boolean,
        targetUnlockKey: String,
        productTitle: String,
    ) {
        val pricing = _pricingCatalog.value
        val finalUnlockKey = if (isVipPlan) VIP_UNLOCK_KEY else targetUnlockKey
        val finalTitle = if (isVipPlan) "全功能永久畅读会员" else productTitle
        val amountFen = if (isVipPlan) pricing.vipUnlockAmountFen else pricing.singleReadingAmountFen
        val amountYuan = if (isVipPlan) pricing.vipUnlockPriceYuan else pricing.singleReadingPriceYuan

        if (!paymentGateway.isConfigured) {
            val ts = SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA).format(Date())
            val orderNo = "ZW$ts${(100..999).random()}"
            _checkoutUiState.value = CheckoutUiState.DirectCollectionPay(
                orderNo = orderNo,
                method = method,
                isVipPlan = isVipPlan,
                amountYuan = amountYuan,
            )
            return
        }

        viewModelScope.launch {
            _checkoutUiState.value = CheckoutUiState.CreatingOrder
            when (val outcome = paymentGateway.createOrder(finalUnlockKey, finalTitle, amountFen, method)) {
                is CreateOrderOutcome.ReadyToPay -> {
                    _checkoutUiState.value = CheckoutUiState.AwaitingPayment(
                        orderNo = outcome.orderNo,
                        method = outcome.method,
                        isVipPlan = isVipPlan,
                        amountYuan = outcome.amountYuan,
                        paySchemeUrl = outcome.paySchemeUrl,
                        h5PayUrl = outcome.h5PayUrl,
                    )
                }

                is CreateOrderOutcome.GatewayNotConfigured -> {
                    _checkoutUiState.value = CheckoutUiState.Error(outcome.message)
                }

                is CreateOrderOutcome.Failed -> {
                    _checkoutUiState.value = CheckoutUiState.Error(outcome.message)
                }
            }
        }
    }

    fun switchDirectPaymentMethod(method: PaymentMethod) {
        val current = _checkoutUiState.value as? CheckoutUiState.DirectCollectionPay ?: return
        _checkoutUiState.value = current.copy(method = method)
    }

    fun confirmDirectPaymentOrder(
        orderNo: String,
        method: PaymentMethod,
        isVipPlan: Boolean,
        targetUnlockKey: String,
        productTitle: String,
        payerNote: String,
        onUnlocked: () -> Unit,
    ) {
        val pricing = _pricingCatalog.value
        val finalUnlockKey = if (isVipPlan) VIP_UNLOCK_KEY else targetUnlockKey
        val finalTitle = if (isVipPlan) "全功能永久畅读会员" else productTitle
        val amountYuan = if (isVipPlan) pricing.vipUnlockPriceYuan else pricing.singleReadingPriceYuan

        viewModelScope.launch {
            repository.recordPaymentAndUnlock(
                orderNo = orderNo,
                unlockKey = finalUnlockKey,
                profileName = _activeInput.value.name,
                productTitle = finalTitle,
                amountYuan = amountYuan,
                paymentMethod = method,
                payerNote = payerNote,
            ).onSuccess {
                _checkoutUiState.value = CheckoutUiState.Idle
                _snackbarMessage.value = if (isVipPlan) {
                    "已解锁全功能永久详批权益，感谢支持！"
                } else {
                    "已为您解锁完整命盘详批，感谢支持！"
                }
                onUnlocked()
            }.onFailure { err ->
                _checkoutUiState.value = CheckoutUiState.Error(
                    err.localizedMessage ?: "保存解锁权益失败，请重试"
                )
            }
        }
    }

    fun verifyPaymentOrder(
        orderNo: String,
        method: PaymentMethod,
        isVipPlan: Boolean,
        targetUnlockKey: String,
        productTitle: String,
        onUnlocked: () -> Unit,
    ) {
        val currentAwaiting = _checkoutUiState.value as? CheckoutUiState.AwaitingPayment
        val pricing = _pricingCatalog.value
        val finalUnlockKey = if (isVipPlan) VIP_UNLOCK_KEY else targetUnlockKey
        val finalTitle = if (isVipPlan) "全功能永久畅读会员" else productTitle
        val amountYuan = currentAwaiting?.amountYuan
            ?: if (isVipPlan) pricing.vipUnlockPriceYuan else pricing.singleReadingPriceYuan

        viewModelScope.launch {
            _checkoutUiState.value = CheckoutUiState.Verifying
            when (val verification = paymentGateway.verifyOrderPaid(orderNo)) {
                is OrderVerificationOutcome.Paid -> {
                    repository.recordPaymentAndUnlock(
                        orderNo = verification.orderNo,
                        unlockKey = finalUnlockKey,
                        profileName = _activeInput.value.name,
                        productTitle = finalTitle,
                        amountYuan = amountYuan,
                        paymentMethod = method,
                        payerNote = "",
                    ).onSuccess {
                        _checkoutUiState.value = CheckoutUiState.Idle
                        _snackbarMessage.value = if (isVipPlan) {
                            "支付成功！已解锁全功能永久详批权益"
                        } else {
                            "支付成功！已为您解锁完整命盘详批"
                        }
                        onUnlocked()
                    }.onFailure { err ->
                        _checkoutUiState.value = CheckoutUiState.Error(
                            err.localizedMessage ?: "保存解锁权益失败，请重试"
                        )
                    }
                }

                is OrderVerificationOutcome.Pending -> {
                    if (currentAwaiting != null) {
                        _checkoutUiState.value = currentAwaiting.copy(statusHint = verification.message)
                    } else {
                        _checkoutUiState.value = CheckoutUiState.Error(verification.message)
                    }
                }

                is OrderVerificationOutcome.Failed -> {
                    _checkoutUiState.value = CheckoutUiState.Error(verification.message)
                }
            }
        }
    }

    companion object {
        const val VIP_UNLOCK_KEY = "VIP_ALL"
        private const val TAG = "DestinyVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
