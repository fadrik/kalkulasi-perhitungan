package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class AppDesignModel {
    MATERIAL_3,
    MINIMAL_CLEAN,
    BENTO_TEGAS
}

enum class AppAccentColor(
    val label: String,
    val primaryLight: Color,
    val primaryLightEnd: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color
) {
    INDIGO(
        label = "Indigo",
        primaryLight = Color(0xFF1E2A78),
        primaryLightEnd = Color(0xFF3949AB),
        containerLight = Color(0xFFE4E7FB),
        onContainerLight = Color(0xFF11184A),
        primaryDark = Color(0xFFA5B4FC),
        onPrimaryDark = Color(0xFF11184A),
        containerDark = Color(0xFF26337A),
        onContainerDark = Color(0xFFE0E7FF)
    ),
    OCEAN(
        label = "Biru Laut",
        primaryLight = Color(0xFF0369A1),
        primaryLightEnd = Color(0xFF0284C7),
        containerLight = Color(0xFFE0F2FE),
        onContainerLight = Color(0xFF0C4A6E),
        primaryDark = Color(0xFF7DD3FC),
        onPrimaryDark = Color(0xFF082F49),
        containerDark = Color(0xFF0C4A6E),
        onContainerDark = Color(0xFFE0F2FE)
    ),
    EMERALD(
        label = "Zamrud",
        primaryLight = Color(0xFF047857),
        primaryLightEnd = Color(0xFF059669),
        containerLight = Color(0xFFD1FAE5),
        onContainerLight = Color(0xFF064E3B),
        primaryDark = Color(0xFF6EE7B7),
        onPrimaryDark = Color(0xFF064E3B),
        containerDark = Color(0xFF065F46),
        onContainerDark = Color(0xFFD1FAE5)
    ),
    VIOLET(
        label = "Ungu",
        primaryLight = Color(0xFF6D28D9),
        primaryLightEnd = Color(0xFF7C3AED),
        containerLight = Color(0xFFEDE9FE),
        onContainerLight = Color(0xFF4C1D95),
        primaryDark = Color(0xFFC4B5FD),
        onPrimaryDark = Color(0xFF2E1065),
        containerDark = Color(0xFF4C1D95),
        onContainerDark = Color(0xFFEDE9FE)
    ),
    AMBER(
        label = "Amber",
        primaryLight = Color(0xFFB45309),
        primaryLightEnd = Color(0xFFD97706),
        containerLight = Color(0xFFFEF3C7),
        onContainerLight = Color(0xFF78350F),
        primaryDark = Color(0xFFFCD34D),
        onPrimaryDark = Color(0xFF451A03),
        containerDark = Color(0xFF78350F),
        onContainerDark = Color(0xFFFEF3C7)
    ),
    CRIMSON(
        label = "Marun",
        primaryLight = Color(0xFFBE123C),
        primaryLightEnd = Color(0xFFE11D48),
        containerLight = Color(0xFFFFE4E6),
        onContainerLight = Color(0xFF881337),
        primaryDark = Color(0xFFFDA4AF),
        onPrimaryDark = Color(0xFF4C0519),
        containerDark = Color(0xFF881337),
        onContainerDark = Color(0xFFFFE4E6)
    ),
    BLACK(
        label = "Hitam",
        primaryLight = Color(0xFF0B0B0E),
        primaryLightEnd = Color(0xFF232329),
        containerLight = Color(0xFFE4E4E7),
        onContainerLight = Color(0xFF09090B),
        primaryDark = Color(0xFFE4E4E7),
        onPrimaryDark = Color(0xFF09090B),
        containerDark = Color(0xFF27272A),
        onContainerDark = Color(0xFFFAFAFA)
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val MinimalCleanShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

val BentoTegasShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

val LocalAccentColor = staticCompositionLocalOf { AppAccentColor.INDIGO }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalDesignModel = staticCompositionLocalOf { AppDesignModel.MATERIAL_3 }
val LocalFontOption = staticCompositionLocalOf { AppFontOption.PLUS_JAKARTA }

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AppAccentColor = AppAccentColor.INDIGO,
    designModel: AppDesignModel = AppDesignModel.MATERIAL_3,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    forceLightSystemBars: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    val useLightIcons = forceLightSystemBars || !isDark
    if (!view.isInEditMode) {
        LaunchedEffect(view, useLightIcons) {
            val window = view.context.findActivity()?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightIcons
            controller.isAppearanceLightNavigationBars = useLightIcons
        }
    }

    val colorScheme = remember(isDark, accentColor) {
        if (isDark) {
        darkColorScheme(
            primary = accentColor.primaryDark,
            onPrimary = accentColor.onPrimaryDark,
            primaryContainer = accentColor.containerDark,
            onPrimaryContainer = accentColor.onContainerDark,
            secondary = Color(0xFF7DD3FC),
            onSecondary = Color(0xFF082F49),
            secondaryContainer = KombinasiBadgeBgDark,
            onSecondaryContainer = KombinasiBadgeFgDark,
            tertiary = Color(0xFF6EE7B7),
            onTertiary = Color(0xFF064E3B),
            tertiaryContainer = Color(0xFF065F46),
            onTertiaryContainer = EmeraldContainer,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceDim = Color(0xFF0A0E1A),
            surfaceBright = Color(0xFF232C47),
            surfaceContainerLowest = Color(0xFF090D18),
            surfaceContainerLow = Color(0xFF111728),
            surfaceContainer = DarkSurface,
            surfaceContainerHigh = DarkSurfaceVariant,
            surfaceContainerHighest = Color(0xFF273252),
            surfaceTint = accentColor.primaryDark,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant,
            error = ErrorDark,
            onError = Color(0xFF450A0A),
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = accentColor.primaryLight,
            onPrimary = Color.White,
            primaryContainer = accentColor.containerLight,
            onPrimaryContainer = accentColor.onContainerLight,
            secondary = AccentCyan,
            onSecondary = Color.White,
            secondaryContainer = AccentCyanContainer,
            onSecondaryContainer = OnAccentCyanContainer,
            tertiary = EmeraldAction,
            onTertiary = Color.White,
            tertiaryContainer = EmeraldContainer,
            onTertiaryContainer = OnEmeraldContainer,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceDim = Color(0xFFE4E8F2),
            surfaceBright = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFE),
            surfaceContainer = LightBackground,
            surfaceContainerHigh = LightSurfaceVariant,
            surfaceContainerHighest = Color(0xFFE3E7F2),
            surfaceTint = accentColor.primaryLight,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = ErrorRed,
            onError = Color.White,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
        }
    }

    val activeShapes = when (designModel) {
        AppDesignModel.MATERIAL_3 -> AppShapes
        AppDesignModel.MINIMAL_CLEAN -> MinimalCleanShapes
        AppDesignModel.BENTO_TEGAS -> BentoTegasShapes
    }

    val appTypography = remember(fontOption) {
        buildAppTypography(fontOption)
    }

    CompositionLocalProvider(
        LocalAccentColor provides accentColor,
        LocalIsDarkTheme provides isDark,
        LocalDesignModel provides designModel,
        LocalFontOption provides fontOption
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            shapes = activeShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
