package com.billingpro.admin.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BillingProDarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = TextPrimary,
    secondary = AccentCyan,
    onSecondary = NavyDeep,
    tertiary = AccentPurple,
    onTertiary = TextPrimary,
    background = NavyDeep,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = AccentRose,
    onError = TextPrimary
)

@Composable
fun BillingProAdminTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BillingProDarkColorScheme,
        typography = BillingProTypography,
        content = content
    )
}
