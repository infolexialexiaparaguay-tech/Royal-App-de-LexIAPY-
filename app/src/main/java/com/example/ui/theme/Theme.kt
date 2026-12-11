package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class RoyalPurpleExtendedColors(
    val deepRoyal: Color,
    val premiumViolet: Color,
    val aiLavender: Color,
    val neonBlue: Color,
    val cardElevated: Color,
    val subtleBorder: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
) {
    val moradoOscuro: Color get() = deepRoyal
    val violetaPremium: Color get() = premiumViolet
    val lavandaIa: Color get() = aiLavender
    val azulNeon: Color get() = neonBlue
    val esmeraldaSeguro: Color get() = success
    val ambarRiesgo: Color get() = warning
    val carmesiAlerta: Color get() = danger
}

val LocalRoyalPurpleColors = staticCompositionLocalOf {
    RoyalPurpleExtendedColors(
        deepRoyal = DeepRoyalPurple,
        premiumViolet = PremiumViolet,
        aiLavender = AiLavender,
        neonBlue = NeonBlue,
        cardElevated = SpaceSurfaceElevated,
        subtleBorder = SpaceBorder,
        success = StatusResolved,
        warning = StatusPending,
        danger = StatusUrgent
    )
}

private val RoyalDarkColorScheme = darkColorScheme(
    primary = PremiumViolet,
    onPrimary = PremiumWhite,
    primaryContainer = DeepRoyalPurple,
    onPrimaryContainer = AiLavender,
    secondary = AiLavender,
    onSecondary = SpaceBlack,
    secondaryContainer = SpaceSurfaceElevated,
    onSecondaryContainer = PremiumWhite,
    tertiary = NeonBlue,
    onTertiary = SpaceBlack,
    background = SpaceBlack,
    onBackground = PremiumWhite,
    surface = SpaceSurface,
    onSurface = PremiumWhite,
    surfaceVariant = SpaceSurfaceElevated,
    onSurfaceVariant = Color(0xFFC4BBE8),
    outline = SpaceBorder,
    error = StatusUrgent,
    onError = PremiumWhite
)

private val RoyalLightColorScheme = lightColorScheme(
    primary = PremiumViolet,
    onPrimary = PremiumWhite,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = DeepRoyalPurple,
    secondary = DeepRoyalPurple,
    onSecondary = PremiumWhite,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = DeepRoyalPurple,
    tertiary = NeonBlue,
    onTertiary = SpaceBlack,
    background = PremiumWhite,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = StatusUrgent,
    onError = PremiumWhite
)

private val RoyalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun RoyalPurpleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> RoyalDarkColorScheme
        else -> RoyalLightColorScheme
    }

    val extendedColors = if (darkTheme) {
        RoyalPurpleExtendedColors(
            deepRoyal = DeepRoyalPurple,
            premiumViolet = PremiumViolet,
            aiLavender = AiLavender,
            neonBlue = NeonBlue,
            cardElevated = SpaceSurfaceElevated,
            subtleBorder = SpaceBorder,
            success = StatusResolved,
            warning = StatusPending,
            danger = StatusUrgent
        )
    } else {
        RoyalPurpleExtendedColors(
            deepRoyal = DeepRoyalPurple,
            premiumViolet = PremiumViolet,
            aiLavender = AiLavender,
            neonBlue = NeonBlue,
            cardElevated = LightSurface,
            subtleBorder = LightBorder,
            success = StatusResolved,
            warning = StatusPending,
            danger = StatusUrgent
        )
    }

    CompositionLocalProvider(LocalRoyalPurpleColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RoyalShapes,
            content = content
        )
    }
}

@Composable
fun LexiaPyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    RoyalPurpleTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
