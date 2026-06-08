package com.pesthub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val PestHubDarkColorScheme = darkColorScheme(
    primary            = BrandGreen,
    onPrimary          = OnBrand,
    primaryContainer   = BrandGreenContainer,
    onPrimaryContainer = TextPrimary,
    secondary          = SeverityModerate,
    onSecondary        = OnBrand,
    tertiary           = SeverityHigh,
    background         = BackgroundPrimary,
    onBackground       = TextPrimary,
    surface            = SurfaceCard,
    onSurface          = TextPrimary,
    surfaceVariant     = SurfaceNested,
    onSurfaceVariant   = TextSecondary,
    outline            = BorderDefault,
    error              = SeverityHigh,
    onError            = TextPrimary
)

// Extended colors untuk akses mudah via MaterialTheme.pestHub
data class PestHubExtendedColors(
    val backgroundPrimary        : Color,
    val surfaceCard              : Color,
    val surfaceNested            : Color,
    val borderDefault            : Color,
    val textPrimary              : Color,
    val textSecondary            : Color,
    val textMuted                : Color,
    val brandGreen               : Color,
    val brandGreenContainer      : Color,
    val severitySafe             : Color,
    val severityModerate         : Color,
    val severityHigh             : Color,
    val severitySafeContainer    : Color,
    val severityModerateContainer: Color,
    val severityHighContainer    : Color,
    val overlay                  : Color,
    val boundingBoxStroke        : Color
)

val LocalPestHubColors = staticCompositionLocalOf {
    PestHubExtendedColors(
        backgroundPrimary         = BackgroundPrimary,
        surfaceCard               = SurfaceCard,
        surfaceNested             = SurfaceNested,
        borderDefault             = BorderDefault,
        textPrimary               = TextPrimary,
        textSecondary             = TextSecondary,
        textMuted                 = TextMuted,
        brandGreen                = BrandGreen,
        brandGreenContainer       = BrandGreenContainer,
        severitySafe              = SeveritySafe,
        severityModerate          = SeverityModerate,
        severityHigh              = SeverityHigh,
        severitySafeContainer     = SeveritySafeContainer,
        severityModerateContainer = SeverityModerateContainer,
        severityHighContainer     = SeverityHighContainer,
        overlay                   = Overlay,
        boundingBoxStroke         = BoundingBoxStroke
    )
}

val MaterialTheme.pestHub: PestHubExtendedColors
    @Composable get() = LocalPestHubColors.current

@Composable
fun PestHubTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPestHubColors provides PestHubExtendedColors(
            backgroundPrimary         = BackgroundPrimary,
            surfaceCard               = SurfaceCard,
            surfaceNested             = SurfaceNested,
            borderDefault             = BorderDefault,
            textPrimary               = TextPrimary,
            textSecondary             = TextSecondary,
            textMuted                 = TextMuted,
            brandGreen                = BrandGreen,
            brandGreenContainer       = BrandGreenContainer,
            severitySafe              = SeveritySafe,
            severityModerate          = SeverityModerate,
            severityHigh              = SeverityHigh,
            severitySafeContainer     = SeveritySafeContainer,
            severityModerateContainer = SeverityModerateContainer,
            severityHighContainer     = SeverityHighContainer,
            overlay                   = Overlay,
            boundingBoxStroke         = BoundingBoxStroke
        )
    ) {
        MaterialTheme(
            colorScheme = PestHubDarkColorScheme,
            typography  = PestHubTypography,
            content     = content
        )
    }
}