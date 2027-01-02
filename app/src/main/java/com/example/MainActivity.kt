package com.example

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiCalculationAction
import com.example.ai.AiTargetFeature
import com.example.ai.GeminiAssistantViewModel
import com.example.ai.configureAppCheck
import com.example.data.AppPreferences
import com.example.domain.ScanPageItem
import com.example.ui.AppScreen
import com.example.ui.CreditSimulationViewModel
import com.example.ui.InsuranceProjectionViewModel
import com.example.ui.InterestConverterViewModel
import com.example.ui.components.GeminiAssistantSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.InputScreen
import com.example.ui.screens.InsuranceProjectionScreen
import com.example.ui.screens.InterestConverterScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppDesignModel
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.LocalDesignModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    KREDIT(Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_kredit"),
    BUNGA(Icons.Rounded.Percent, Icons.Outlined.Percent, "nav_bunga"),
    ASURANSI(Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_asuransi"),
    PDF(Icons.Rounded.PictureAsPdf, Icons.Outlined.PictureAsPdf, "nav_pdf"),
    SCANNER(Icons.Rounded.DocumentScanner, Icons.Outlined.DocumentScanner, "nav_scanner");

    fun label(s: AppStrings): String = when (this) {
        KREDIT -> s.navKredit
        BUNGA -> s.navBunga
        ASURANSI -> s.navAsuransi
        PDF -> s.navPdf
        SCANNER -> s.navScanner
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        var firstSplashDone by mutableStateOf(savedInstanceState != null)
        if (!firstSplashDone) {
            val contentView = findViewById<View>(android.R.id.content)
            contentView.viewTreeObserver.addOnPreDrawListener(
                object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        return if (firstSplashDone) {
                            contentView.viewTreeObserver.removeOnPreDrawListener(this)
                            true
                        } else {
                            false
                        }
                    }
                }
            )
            Handler(Looper.getMainLooper()).postDelayed({
                firstSplashDone = true
            }, 1000L)
        }

        setContent {
            SimulasiKreditApp(firstSplashDone = firstSplashDone)
        }
    }
}

@Composable
private fun SimulasiKreditApp(firstSplashDone: Boolean = true) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }

    var themeMode by remember { mutableStateOf(prefs.loadThemeMode()) }
    var accentColor by remember { mutableStateOf(prefs.loadAccentColor()) }
    var designModel by remember { mutableStateOf(prefs.loadDesignModel()) }
    var fontOption by remember { mutableStateOf(prefs.loadFontOption()) }
    var language by remember { mutableStateOf(prefs.loadLanguage()) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var mountMainContent by remember { mutableStateOf(!showSplash) }

    LaunchedEffect(firstSplashDone) {
        if (firstSplashDone && !mountMainContent) {
            withFrameNanos { }
            mountMainContent = true
        }
    }

    val strings = remember(language) { language.strings() }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings
    ) {
    MyApplicationTheme(
        themeMode = themeMode,
        accentColor = accentColor,
        designModel = designModel,
        fontOption = fontOption,
        forceLightSystemBars = showSplash
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (mountMainContent) {
                MainAppContent(
                    prefs = prefs,
                    strings = strings,
                    themeMode = themeMode,
                    accentColor = accentColor,
                    designModel = designModel,
                    fontOption = fontOption,
                    language = language,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        prefs.saveThemeMode(mode)
                    },
                    onAccentColorChange = { color ->
                        accentColor = color
                        prefs.saveAccentColor(color)
                    },
                    onDesignModelChange = { model ->
                        designModel = model
                        prefs.saveDesignModel(model)
                    },
                    onFontOptionChange = { font ->
                        fontOption = font
                        prefs.saveFontOption(font)
                    },
                    onLanguageChange = { newLang ->
                        language = newLang
                        prefs.saveLanguage(newLang)
                    }
                )
            }

            AnimatedVisibility(
                visible = showSplash,
                enter = EnterTransition.None,
                exit = fadeOut(animationSpec = tween(300))
            ) {
                SplashScreen(
                    onFinished = { showSplash = false },
                    isReady = firstSplashDone
                )
            }
        }
    }
    }
}

@Composable
private fun MainAppContent(
    prefs: AppPreferences,
    strings: AppStrings,
    themeMode: ThemeMode,
    accentColor: AppAccentColor,
    designModel: AppDesignModel,
    fontOption: AppFontOption,
    language: AppLanguage,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AppAccentColor) -> Unit,
    onDesignModelChange: (AppDesignModel) -> Unit,
    onFontOptionChange: (AppFontOption) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAiAssistant by rememberSaveable { mutableStateOf(false) }
    var aiAttachResultContext by rememberSaveable { mutableStateOf(false) }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var scannerDraftPages by remember { mutableStateOf<List<ScanPageItem>>(emptyList()) }
    var scannerDraftTitle by remember { mutableStateOf("") }

    val creditVm: CreditSimulationViewModel = viewModel(factory = CreditSimulationViewModel.Factory(prefs))
    val interestVm: InterestConverterViewModel = viewModel(factory = InterestConverterViewModel.Factory(prefs))
    val insuranceVm: InsuranceProjectionViewModel = viewModel(factory = InsuranceProjectionViewModel.Factory(prefs))
    val aiVm: GeminiAssistantViewModel = viewModel()

    val isCreditResultScreen by remember(creditVm) {
        creditVm.uiState
            .map { it.currentScreen == AppScreen.RESULT && it.activeResult != null }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val savedTabName = remember { prefs.loadLastTab(AppTab.KREDIT.name) }
    var currentTab by rememberSaveable {
        mutableStateOf(
            runCatching { AppTab.valueOf(savedTabName) }.getOrDefault(AppTab.KREDIT)
        )
    }

    fun selectTab(tab: AppTab) {
        currentTab = tab
        prefs.saveLastTab(tab.name)
    }

    val showResultFullScreen = currentTab == AppTab.KREDIT && isCreditResultScreen

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            if (showResultFullScreen) {
                val creditState by creditVm.uiState.collectAsStateWithLifecycle()
                val activeCreditResult = creditState.activeResult
                if (activeCreditResult != null) {
                    ResultScreen(
                        result = activeCreditResult,
                        availableTenorYears = creditState.tenorResults.keys.sorted(),
                        selectedTenorYear = activeCreditResult.tenorTahun,
                        onSelectTenorYear = creditVm::onSelectResultTenorYear,
                        onBackToInput = creditVm::onBackToInput,
                        onOpenAiAssistant = {
                            aiAttachResultContext = true
                            showAiAssistant = true
                        }
                    )
                }
            } else if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    val activeModel = LocalDesignModel.current
                    Row(modifier = Modifier.fillMaxHeight()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val tabLabel = tab.label(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 11.sp
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = if (activeModel == AppDesignModel.MINIMAL_CLEAN) {
                                            Color.Transparent
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                        if (activeModel != AppDesignModel.MATERIAL_3) {
                            VerticalDivider(
                                thickness = if (activeModel == AppDesignModel.BENTO_TEGAS) 1.5.dp else 0.75.dp,
                                color = if (activeModel == AppDesignModel.BENTO_TEGAS) {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                }
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        TabContent(
                            currentTab = currentTab,
                            creditVm = creditVm,
                            interestVm = interestVm,
                            insuranceVm = insuranceVm,
                            selectedPdfUri = selectedPdfUri,
                            onPdfUriSelected = { selectedPdfUri = it },
                            scannerDraftPages = scannerDraftPages,
                            scannerDraftTitle = scannerDraftTitle,
                            onScannerDraftPagesChange = { scannerDraftPages = it },
                            onScannerDraftTitleChange = { scannerDraftTitle = it },
                            onOpenPdfInTab = { uri ->
                                selectedPdfUri = uri
                                selectTab(AppTab.PDF)
                            },
                            onOpenSettings = { showSettings = true },
                            onOpenAiAssistant = {
                                aiAttachResultContext = false
                                showAiAssistant = true
                            },
                            contentWindowInsets = WindowInsets.statusBars,
                            applyBottomBarNavPadding = true
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        val activeModel = LocalDesignModel.current
                        Column {
                            if (activeModel != AppDesignModel.MATERIAL_3) {
                                HorizontalDivider(
                                    thickness = if (activeModel == AppDesignModel.BENTO_TEGAS) 1.5.dp else 0.75.dp,
                                    color = if (activeModel == AppDesignModel.BENTO_TEGAS) {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    }
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = if (activeModel == AppDesignModel.MATERIAL_3) 4.dp else 0.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val tabLabel = tab.label(strings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabLabel,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 11.sp
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = if (activeModel == AppDesignModel.MINIMAL_CLEAN) {
                                                Color.Transparent
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { outerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(outerPadding)
                            .consumeWindowInsets(outerPadding)
                    ) {
                        TabContent(
                            currentTab = currentTab,
                            creditVm = creditVm,
                            interestVm = interestVm,
                            insuranceVm = insuranceVm,
                            selectedPdfUri = selectedPdfUri,
                            onPdfUriSelected = { selectedPdfUri = it },
                            scannerDraftPages = scannerDraftPages,
                            scannerDraftTitle = scannerDraftTitle,
                            onScannerDraftPagesChange = { scannerDraftPages = it },
                            onScannerDraftTitleChange = { scannerDraftTitle = it },
                            onOpenPdfInTab = { uri ->
                                selectedPdfUri = uri
                                selectTab(AppTab.PDF)
                            },
                            onOpenSettings = { showSettings = true },
                            onOpenAiAssistant = {
                                aiAttachResultContext = false
                                showAiAssistant = true
                            },
                            contentWindowInsets = WindowInsets.statusBars,
                            applyBottomBarNavPadding = false
                        )
                    }
                }
            }
        }

        if (showSettings) {
            SettingsSheet(
                themeMode = themeMode,
                accentColor = accentColor,
                designModel = designModel,
                fontOption = fontOption,
                language = language,
                onThemeModeChange = onThemeModeChange,
                onAccentColorChange = onAccentColorChange,
                onDesignModelChange = onDesignModelChange,
                onFontOptionChange = onFontOptionChange,
                onLanguageChange = onLanguageChange,
                onDismiss = { showSettings = false }
            )
        }

        if (showAiAssistant) {
            val creditState by creditVm.uiState.collectAsStateWithLifecycle()
            val interestState by interestVm.uiState.collectAsStateWithLifecycle()
            val insuranceState by insuranceVm.uiState.collectAsStateWithLifecycle()
            val activeResult = if (aiAttachResultContext) creditState.activeResult else null
            val activeFeature = when (currentTab) {
                AppTab.BUNGA -> AiTargetFeature.INTEREST
                AppTab.ASURANSI -> AiTargetFeature.INSURANCE
                else -> AiTargetFeature.CREDIT
            }
            GeminiAssistantSheet(
                viewModel = aiVm,
                activeFeature = activeFeature,
                creditInput = creditState.input,
                interestInput = interestState.input,
                insuranceInput = insuranceState.input,
                contextLabel = activeResult?.unitDisplay,
                simulationContext = activeResult?.shareText,
                onActionCalculated = { action ->
                    when (action) {
                        is AiCalculationAction.Credit ->
                            creditVm.applyAiCalculation(action.input, action.result, openResultScreen = false)
                        is AiCalculationAction.Interest ->
                            interestVm.applyAiCalculation(action.input, action.result)
                        is AiCalculationAction.Insurance ->
                            insuranceVm.applyAiCalculation(action.input, action.result)
                    }
                },
                onOpenCalculatedResult = { action ->
                    when (action) {
                        is AiCalculationAction.Credit -> {
                            creditVm.applyAiCalculation(action.input, action.result, openResultScreen = true)
                            selectTab(AppTab.KREDIT)
                        }
                        is AiCalculationAction.Interest -> {
                            interestVm.applyAiCalculation(action.input, action.result)
                            selectTab(AppTab.BUNGA)
                        }
                        is AiCalculationAction.Insurance -> {
                            insuranceVm.applyAiCalculation(action.input, action.result)
                            selectTab(AppTab.ASURANSI)
                        }
                    }
                    showAiAssistant = false
                },
                onDismiss = { showAiAssistant = false }
            )
        }
}

@Composable
private fun TabContent(
    currentTab: AppTab,
    creditVm: CreditSimulationViewModel,
    interestVm: InterestConverterViewModel,
    insuranceVm: InsuranceProjectionViewModel,
    selectedPdfUri: Uri?,
    onPdfUriSelected: (Uri?) -> Unit,
    scannerDraftPages: List<ScanPageItem>,
    scannerDraftTitle: String,
    onScannerDraftPagesChange: (List<ScanPageItem>) -> Unit,
    onScannerDraftTitleChange: (String) -> Unit,
    onOpenPdfInTab: (Uri) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    contentWindowInsets: WindowInsets,
    applyBottomBarNavPadding: Boolean
) {
    AnimatedContent(
        targetState = currentTab,
        transitionSpec = {
            fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(90))
        },
        label = "tab_transition"
    ) { tab ->
        when (tab) {
            AppTab.KREDIT -> {
                val creditState by creditVm.uiState.collectAsStateWithLifecycle()
                InputScreen(
                    uiState = creditState,
                    onPaketChange = creditVm::onPaketChange,
                    onWilayahChange = creditVm::onWilayahChange,
                    onKategoriChange = creditVm::onKategoriChange,
                    onNamaUnitChange = creditVm::onNamaUnitChange,
                    onOtrChange = creditVm::onOtrChange,
                    onTenorChange = creditVm::onTenorChange,
                    onJenisAsuransiChange = creditVm::onJenisAsuransiChange,
                    onBungaForYearChange = creditVm::onBungaForYearChange,
                    onProvisiForYearChange = creditVm::onProvisiForYearChange,
                    onAdminChange = creditVm::onAdminChange,
                    onTjhChange = creditVm::onTjhChange,
                    onToggleRider = creditVm::onToggleRider,
                    onClearRiders = creditVm::onClearRiders,
                    onAsuransiLainChange = creditVm::onAsuransiLainChange,
                    onMetodeChange = creditVm::onMetodeChange,
                    onDpPersenChange = creditVm::onDpPersenChange,
                    onTdpTargetChange = creditVm::onTdpTargetChange,
                    onAngsuranTargetChange = creditVm::onAngsuranTargetChange,
                    onAdminMasukPhChange = creditVm::onAdminMasukPhChange,
                    onProvisiMasukPhChange = creditVm::onProvisiMasukPhChange,
                    onAsuransiMasukPhChange = creditVm::onAsuransiMasukPhChange,
                    onPakaiAddbChange = creditVm::onPakaiAddbChange,
                    onCalculate = creditVm::onCalculate,
                    onReset = creditVm::onResetForm,
                    onOpenSettings = onOpenSettings,
                    onOpenAiAssistant = onOpenAiAssistant,
                    contentWindowInsets = contentWindowInsets,
                    applyBottomBarNavPadding = applyBottomBarNavPadding
                )
            }
            AppTab.BUNGA -> {
                val interestState by interestVm.uiState.collectAsStateWithLifecycle()
                InterestConverterScreen(
                    uiState = interestState,
                    onModeChange = interestVm::onModeChange,
                    onTimingChange = interestVm::onTimingChange,
                    onRateChange = interestVm::onRateChange,
                    onTenorChange = interestVm::onTenorChange,
                    onCalculate = interestVm::onCalculate,
                    onSwapWithResult = interestVm::onSwapWithResult,
                    onReset = interestVm::onReset,
                    onOpenSettings = onOpenSettings,
                    onOpenAiAssistant = onOpenAiAssistant,
                    contentWindowInsets = contentWindowInsets
                )
            }
            AppTab.ASURANSI -> {
                val insuranceState by insuranceVm.uiState.collectAsStateWithLifecycle()
                InsuranceProjectionScreen(
                    uiState = insuranceState,
                    onKategoriChange = insuranceVm::onKategoriChange,
                    onWilayahChange = insuranceVm::onWilayahChange,
                    onOtrChange = insuranceVm::onOtrChange,
                    onTjhOptionChange = insuranceVm::onTjhOptionChange,
                    onToggleRider = insuranceVm::onToggleRider,
                    onClearRiders = insuranceVm::onClearRiders,
                    onAsuransiLainChange = insuranceVm::onAsuransiLainChange,
                    onTenorChange = insuranceVm::onTenorChange,
                    onCalculate = insuranceVm::onCalculate,
                    onReset = insuranceVm::onReset,
                    onOpenSettings = onOpenSettings,
                    onOpenAiAssistant = onOpenAiAssistant,
                    contentWindowInsets = contentWindowInsets
                )
            }
            AppTab.PDF -> PdfViewerScreen(
                selectedUri = selectedPdfUri,
                onUriSelected = onPdfUriSelected,
                onOpenSettings = onOpenSettings,
                contentWindowInsets = contentWindowInsets
            )
            AppTab.SCANNER -> ScannerScreen(
                draftPages = scannerDraftPages,
                draftTitle = scannerDraftTitle,
                onDraftPagesChange = onScannerDraftPagesChange,
                onDraftTitleChange = onScannerDraftTitleChange,
                onOpenPdfInViewer = onOpenPdfInTab,
                onOpenSettings = onOpenSettings,
                contentWindowInsets = contentWindowInsets
            )
        }
    }
}
