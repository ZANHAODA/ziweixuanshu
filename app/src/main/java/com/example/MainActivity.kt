package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.DestinyAiService
import com.example.data.local.AppDatabase
import com.example.data.model.AnalysisType
import com.example.data.model.BirthProfile
import com.example.data.payment.PaymentGatewayClient
import com.example.data.repository.DestinyRepository
import com.example.firebase.configureAppCheck
import com.example.ui.components.BirthChartInputView
import com.example.ui.components.PaymentPaywallDialog
import com.example.ui.components.ProfileEditorDialog
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.BaZiChartScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.ZiWeiChartScreen
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ZiWeiXuanShuTheme
import com.example.viewmodel.ActiveBirthInput
import com.example.viewmodel.CloudListState
import com.example.viewmodel.DestinyViewModel
import com.example.viewmodel.PaywallRequest

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ZIWEI("ziwei_chart", R.string.nav_ziwei, Icons.Rounded.Explore, Icons.Outlined.Explore),
    BAZI("bazi_chart", R.string.nav_bazi, Icons.Rounded.ViewColumn, Icons.Outlined.ViewColumn),
    ANALYSIS("analysis", R.string.nav_analysis, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILES("profiles", R.string.nav_profiles, Icons.Rounded.FolderShared, Icons.Outlined.FolderShared),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch Intent for Firebase AI Logic
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-edge dark obsidian bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
        )

        setContent {
            ZiWeiXuanShuTheme {
                ZiWeiXuanShuAppShell()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZiWeiXuanShuAppShell() {
    val viewModel: DestinyViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = AppDatabase.getInstance(app)
                DestinyViewModel(
                    repository = DestinyRepository(db.destinyDao()),
                    paymentGateway = PaymentGatewayClient(app),
                    aiService = DestinyAiService(),
                )
            }
        }
    )

    val activeInput by viewModel.activeInput.collectAsStateWithLifecycle()
    val hasGeneratedChart by viewModel.hasGeneratedChart.collectAsStateWithLifecycle()
    val targetYear by viewModel.targetYear.collectAsStateWithLifecycle()
    val baZiChart by viewModel.baZiChart.collectAsStateWithLifecycle()
    val ziWeiChart by viewModel.ziWeiChart.collectAsStateWithLifecycle()
    val selectedPalaceBranch by viewModel.selectedPalaceBranch.collectAsStateWithLifecycle()
    val flyDisplayMode by viewModel.flyDisplayMode.collectAsStateWithLifecycle()
    val showSanFangLines by viewModel.showSanFangLines.collectAsStateWithLifecycle()
    val selectedAnalysisType by viewModel.selectedAnalysisType.collectAsStateWithLifecycle()
    val aiReadingState by viewModel.aiReadingState.collectAsStateWithLifecycle()
    val fortuneScoreState by viewModel.fortuneScoreState.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val analysisRecordsState by viewModel.analysisRecordsState.collectAsStateWithLifecycle()
    val pricingCatalog by viewModel.pricingCatalog.collectAsStateWithLifecycle()
    val checkoutUiState by viewModel.checkoutUiState.collectAsStateWithLifecycle()
    val unlockedKeys by viewModel.unlockedKeys.collectAsStateWithLifecycle()
    val paymentOrders by viewModel.paymentOrders.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.ZIWEI) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editorInitialInput by remember { mutableStateOf<ActiveBirthInput?>(null) }
    var isEditingExisting by remember { mutableStateOf(false) }
    var pendingPaywall by remember { mutableStateOf<PaywallRequest?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val currentReadingKey = remember(activeInput, selectedAnalysisType, targetYear) {
        viewModel.readingUnlockKey(activeInput, selectedAnalysisType, targetYear)
    }
    val currentFortuneKey = remember(activeInput, targetYear) {
        viewModel.fortuneUnlockKey(activeInput, targetYear)
    }
    val isVipUnlocked = unlockedKeys.contains(DestinyViewModel.VIP_UNLOCK_KEY)
    val isCurrentReadingUnlocked = viewModel.isKeyUnlocked(currentReadingKey, unlockedKeys)
    val isCurrentFortuneUnlocked = viewModel.isKeyUnlocked(currentFortuneKey, unlockedKeys)

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    if (currentTab != AppTab.ZIWEI) {
        BackHandler {
            currentTab = AppTab.ZIWEI
        }
    }

    fun openNewProfileEditor() {
        editorInitialInput = activeInput
        isEditingExisting = false
        showEditorDialog = true
    }

    fun openEditProfileEditor(profile: BirthProfile) {
        editorInitialInput = ActiveBirthInput(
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
        isEditingExisting = true
        showEditorDialog = true
    }

    fun openPaywall(request: PaywallRequest) {
        viewModel.resetCheckoutState()
        pendingPaywall = request
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                AppTab.ZIWEI -> "紫微斗数 · 飞星四化"
                                AppTab.BAZI -> "四柱八字排盘"
                                AppTab.ANALYSIS -> "专家解析与运势预测"
                                AppTab.PROFILES -> "我的命例档案"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { openNewProfileEditor() },
                            modifier = Modifier.testTag("topbar_new_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_profile),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                val savedProfiles = (profilesState as? CloudListState.Success)?.items.orEmpty()

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppTab.ZIWEI -> if (!hasGeneratedChart) {
                            BirthChartInputView(
                                chartTitle = "紫微斗数 · 飞星四化排盘",
                                chartSubtitle = "请先选择公历出生年月日时与性别，系统将为您排演十二宫主星、生年四化与宫干飞星轨迹。",
                                submitButtonLabel = "立即排盘 · 查看紫微详盘",
                                initialInput = activeInput,
                                savedProfiles = savedProfiles,
                                onSelectSavedProfile = viewModel::selectProfile,
                                onSubmitBirthData = viewModel::submitBirthInputAndChart,
                            )
                        } else {
                            ZiWeiChartScreen(
                                activeInput = activeInput,
                                ziWeiChart = ziWeiChart,
                                selectedPalaceBranch = selectedPalaceBranch,
                                flyDisplayMode = flyDisplayMode,
                                showSanFangLines = showSanFangLines,
                                targetYear = targetYear,
                                onSelectPalace = viewModel::selectPalace,
                                onSelectFlyMode = viewModel::setFlyDisplayMode,
                                onToggleSanFang = viewModel::toggleSanFangLines,
                                onChangeTargetYear = viewModel::updateTargetYear,
                                onOpenQuickEdit = viewModel::returnToBirthInput,
                                onNavigateToSiHuaAnalysis = {
                                    viewModel.selectAnalysisType(AnalysisType.ZIWEI_SIHUA)
                                    currentTab = AppTab.ANALYSIS
                                    viewModel.generateDetailedAnalysis(AnalysisType.ZIWEI_SIHUA)
                                },
                            )
                        }

                        AppTab.BAZI -> if (!hasGeneratedChart) {
                            BirthChartInputView(
                                chartTitle = "四柱八字 · 五行十神排盘",
                                chartSubtitle = "请先选择公历出生年月日时与性别，系统将为您精准排演四柱干支、十神藏干、喜用神与大运流年。",
                                submitButtonLabel = "立即排盘 · 查看八字详盘",
                                initialInput = activeInput,
                                savedProfiles = savedProfiles,
                                onSelectSavedProfile = viewModel::selectProfile,
                                onSubmitBirthData = viewModel::submitBirthInputAndChart,
                            )
                        } else {
                            BaZiChartScreen(
                                activeInput = activeInput,
                                baZiChart = baZiChart,
                                targetYear = targetYear,
                                onChangeTargetYear = viewModel::updateTargetYear,
                                onOpenQuickEdit = viewModel::returnToBirthInput,
                                onNavigateToBaZiAnalysis = {
                                    viewModel.selectAnalysisType(AnalysisType.BAZI_DESTINY)
                                    currentTab = AppTab.ANALYSIS
                                    viewModel.generateDetailedAnalysis(AnalysisType.BAZI_DESTINY)
                                },
                            )
                        }

                        AppTab.ANALYSIS -> if (!hasGeneratedChart) {
                            BirthChartInputView(
                                chartTitle = "专家解析 · 先选生辰排盘",
                                chartSubtitle = "请先选择出生年月日时完成排盘，即可合参紫微斗数与四柱八字并获取专家解析与流年运势。",
                                submitButtonLabel = "完成排盘 · 进入专家解析",
                                initialInput = activeInput,
                                savedProfiles = savedProfiles,
                                onSelectSavedProfile = viewModel::selectProfile,
                                onSubmitBirthData = viewModel::submitBirthInputAndChart,
                            )
                        } else {
                            AnalysisScreen(
                                activeInput = activeInput,
                                baZiChart = baZiChart,
                                ziWeiChart = ziWeiChart,
                                targetYear = targetYear,
                                selectedAnalysisType = selectedAnalysisType,
                                aiReadingState = aiReadingState,
                                fortuneScoreState = fortuneScoreState,
                                recordsState = analysisRecordsState,
                                pricingCatalog = pricingCatalog,
                                isCurrentReadingUnlocked = isCurrentReadingUnlocked,
                                isCurrentFortuneUnlocked = isCurrentFortuneUnlocked,
                                isVipUnlocked = isVipUnlocked,
                                onChangeTargetYear = viewModel::updateTargetYear,
                                onSelectAnalysisType = viewModel::selectAnalysisType,
                                onGenerateAnalysis = { type, question ->
                                    viewModel.generateDetailedAnalysis(type, question)
                                },
                                onGenerateFortuneForecast = viewModel::generateAnnualFortuneForecast,
                                onRequestUnlockReading = {
                                    openPaywall(
                                        PaywallRequest(
                                            unlockKey = currentReadingKey,
                                            productTitle = "${activeInput.name} · ${selectedAnalysisType.title}",
                                        )
                                    )
                                },
                                onRequestUnlockFortune = {
                                    openPaywall(
                                        PaywallRequest(
                                            unlockKey = currentFortuneKey,
                                            productTitle = "${activeInput.name} · ${targetYear}年流年运势精测",
                                        )
                                    )
                                },
                                onSaveReading = viewModel::saveCurrentReadingToLocal,
                                onDeleteRecord = viewModel::deleteAnalysisRecord,
                            )
                        }

                        AppTab.PROFILES -> ProfilesScreen(
                            activeInput = activeInput,
                            profilesState = profilesState,
                            pricingCatalog = pricingCatalog,
                            paymentOrders = paymentOrders,
                            isVipUnlocked = isVipUnlocked,
                            onSelectProfile = { profile ->
                                viewModel.selectProfile(profile)
                                currentTab = AppTab.ZIWEI
                            },
                            onCreateNewProfile = { openNewProfileEditor() },
                            onEditProfile = { openEditProfileEditor(it) },
                            onDeleteProfile = viewModel::deleteBirthProfile,
                            onUpgradeVip = {
                                openPaywall(
                                    PaywallRequest(
                                        unlockKey = DestinyViewModel.VIP_UNLOCK_KEY,
                                        productTitle = "紫微玄枢 · 全功能永久畅读版",
                                        defaultVipSelected = true,
                                    )
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        ProfileEditorDialog(
            initialInput = editorInitialInput,
            isEditingExisting = isEditingExisting,
            onDismiss = { showEditorDialog = false },
            onSave = { existingId, name, gender, year, month, day, hour, minute, birthPlace, notes ->
                viewModel.saveBirthProfile(
                    existingId = existingId,
                    name = name,
                    gender = gender,
                    year = year,
                    month = month,
                    day = day,
                    hour = hour,
                    minute = minute,
                    birthPlace = birthPlace,
                    notes = notes,
                    onComplete = { showEditorDialog = false },
                )
            },
        )
    }

    val activePaywall = pendingPaywall
    if (activePaywall != null) {
        PaymentPaywallDialog(
            productTitle = activePaywall.productTitle,
            pricingCatalog = pricingCatalog,
            checkoutState = checkoutUiState,
            defaultVipSelected = activePaywall.defaultVipSelected,
            onDismiss = {
                viewModel.resetCheckoutState()
                pendingPaywall = null
            },
            onInitiatePayment = { method, isVipPlan ->
                viewModel.initiatePaymentOrder(
                    method = method,
                    isVipPlan = isVipPlan,
                    targetUnlockKey = activePaywall.unlockKey,
                    productTitle = activePaywall.productTitle,
                )
            },
            onVerifyOrderPaid = { orderNo, method, isVipPlan ->
                viewModel.verifyPaymentOrder(
                    orderNo = orderNo,
                    method = method,
                    isVipPlan = isVipPlan,
                    targetUnlockKey = activePaywall.unlockKey,
                    productTitle = activePaywall.productTitle,
                    onUnlocked = { pendingPaywall = null },
                )
            },
            onConfirmDirectPayment = { orderNo, method, isVipPlan, payerNote ->
                viewModel.confirmDirectPaymentOrder(
                    orderNo = orderNo,
                    method = method,
                    isVipPlan = isVipPlan,
                    targetUnlockKey = activePaywall.unlockKey,
                    productTitle = activePaywall.productTitle,
                    payerNote = payerNote,
                    onUnlocked = { pendingPaywall = null },
                )
            },
            onSwitchDirectMethod = viewModel::switchDirectPaymentMethod,
            onNotifyMessage = viewModel::showMessage,
        )
    }
}
