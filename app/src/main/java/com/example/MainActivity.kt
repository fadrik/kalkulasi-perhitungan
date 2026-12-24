package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppPreferences
import com.example.ui.AppScreen
import com.example.ui.CreditSimulationViewModel
import com.example.ui.InsuranceProjectionViewModel
import com.example.ui.InterestConverterViewModel
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.InputScreen
import com.example.ui.screens.InsuranceProjectionScreen
import com.example.ui.screens.InterestConverterScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    KREDIT("Kredit", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_kredit"),
    BUNGA("Bunga", Icons.Rounded.Percent, Icons.Outlined.Percent, "nav_bunga"),
    ASURANSI("Asuransi", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_asuransi"),
    PDF("PDF", Icons.Rounded.PictureAsPdf, Icons.Outlined.PictureAsPdf, "nav_pdf")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SimulasiKreditApp()
        }
    }
}

@Composable
private fun SimulasiKreditApp() {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }

    var themeMode by remember { mutableStateOf(prefs.loadThemeMode()) }
    var accentColor by remember { mutableStateOf(prefs.loadAccentColor()) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }

    val creditVm: CreditSimulationViewModel = viewModel(factory = CreditSimulationViewModel.Factory(prefs))
    val interestVm: InterestConverterViewModel = viewModel(factory = InterestConverterViewModel.Factory(prefs))
    val insuranceVm: InsuranceProjectionViewModel = viewModel(factory = InsuranceProjectionViewModel.Factory(prefs))

    val creditState by creditVm.uiState.collectAsStateWithLifecycle()
    val interestState by interestVm.uiState.collectAsStateWithLifecycle()
    val insuranceState by insuranceVm.uiState.collectAsStateWithLifecycle()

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

    val showResultFullScreen = currentTab == AppTab.KREDIT &&
        creditState.currentScreen == AppScreen.RESULT &&
        creditState.result != null

    MyApplicationTheme(
        themeMode = themeMode,
        accentColor = accentColor
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            if (showResultFullScreen) {
                val result = creditState.result
                if (result != null) {
                    ResultScreen(
                        result = result,
                        onBackToInput = creditVm::onBackToInput
                    )
                }
            } else if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        TabContent(
                            currentTab = currentTab,
                            creditVm = creditVm,
                            interestVm = interestVm,
                            insuranceVm = insuranceVm,
                            creditState = creditState,
                            interestState = interestState,
                            insuranceState = insuranceState,
                            selectedPdfUri = selectedPdfUri,
                            onPdfUriSelected = { selectedPdfUri = it },
                            onOpenSettings = { showSettings = true },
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
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                ) { outerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(outerPadding)
                    ) {
                        TabContent(
                            currentTab = currentTab,
                            creditVm = creditVm,
                            interestVm = interestVm,
                            insuranceVm = insuranceVm,
                            creditState = creditState,
                            interestState = interestState,
                            insuranceState = insuranceState,
                            selectedPdfUri = selectedPdfUri,
                            onPdfUriSelected = { selectedPdfUri = it },
                            onOpenSettings = { showSettings = true },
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
                onThemeModeChange = { mode ->
                    themeMode = mode
                    prefs.saveThemeMode(mode)
                },
                onAccentColorChange = { color ->
                    accentColor = color
                    prefs.saveAccentColor(color)
                },
                onOpenPdfPicker = {
                    selectTab(AppTab.PDF)
                },
                onDismiss = { showSettings = false }
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(420))
        ) {
            SplashScreen(onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun TabContent(
    currentTab: AppTab,
    creditVm: CreditSimulationViewModel,
    interestVm: InterestConverterViewModel,
    insuranceVm: InsuranceProjectionViewModel,
    creditState: com.example.ui.CreditSimulationUiState,
    interestState: com.example.ui.InterestConverterUiState,
    insuranceState: com.example.ui.InsuranceProjectionUiState,
    selectedPdfUri: Uri?,
    onPdfUriSelected: (Uri?) -> Unit,
    onOpenSettings: () -> Unit,
    contentWindowInsets: WindowInsets,
    applyBottomBarNavPadding: Boolean
) {
    AnimatedContent(
        targetState = currentTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "tab_transition"
    ) { tab ->
        when (tab) {
            AppTab.KREDIT -> InputScreen(
                uiState = creditState,
                onPaketChange = creditVm::onPaketChange,
                onWilayahChange = creditVm::onWilayahChange,
                onKategoriChange = creditVm::onKategoriChange,
                onNamaUnitChange = creditVm::onNamaUnitChange,
                onOtrChange = creditVm::onOtrChange,
                onTenorChange = creditVm::onTenorChange,
                onJenisAsuransiChange = creditVm::onJenisAsuransiChange,
                onBungaChange = creditVm::onBungaChange,
                onProvisiChange = creditVm::onProvisiChange,
                onAdminChange = creditVm::onAdminChange,
                onTjhChange = creditVm::onTjhChange,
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
                contentWindowInsets = contentWindowInsets,
                applyBottomBarNavPadding = applyBottomBarNavPadding
            )
            AppTab.BUNGA -> InterestConverterScreen(
                uiState = interestState,
                onModeChange = interestVm::onModeChange,
                onTimingChange = interestVm::onTimingChange,
                onRateChange = interestVm::onRateChange,
                onTenorChange = interestVm::onTenorChange,
                onCalculate = interestVm::onCalculate,
                onSwapWithResult = interestVm::onSwapWithResult,
                onReset = interestVm::onReset,
                onOpenSettings = onOpenSettings,
                contentWindowInsets = contentWindowInsets
            )
            AppTab.ASURANSI -> InsuranceProjectionScreen(
                uiState = insuranceState,
                onKategoriChange = insuranceVm::onKategoriChange,
                onWilayahChange = insuranceVm::onWilayahChange,
                onOtrChange = insuranceVm::onOtrChange,
                onTjhChange = insuranceVm::onTjhChange,
                onTenorChange = insuranceVm::onTenorChange,
                onCalculate = insuranceVm::onCalculate,
                onReset = insuranceVm::onReset,
                onOpenSettings = onOpenSettings,
                contentWindowInsets = contentWindowInsets
            )
            AppTab.PDF -> PdfViewerScreen(
                selectedUri = selectedPdfUri,
                onUriSelected = onPdfUriSelected,
                onOpenSettings = onOpenSettings,
                contentWindowInsets = contentWindowInsets
            )
        }
    }
}
