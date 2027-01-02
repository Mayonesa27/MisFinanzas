package com.mario.misfinanzas.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.mario.misfinanzas.data.AppAccent

val IncomeGreen = Color(0xFF16A34A)
val ExpenseRed = Color(0xFFDC2626)
val TransferBlue = Color(0xFF2563EB)
val BalanceCardColor = Color(0xFF0F766E)
val CategoryPalette: List<Long> = listOf(
    0xFFEF4444, 0xFFF59E0B, 0xFF10B981, 0xFF0EA5E9,
    0xFF2563EB, 0xFF8B5CF6, 0xFFEC4899, 0xFF64748B,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color.White,
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF172554),
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF422006),
    background = Color(0xFF0E1418),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF161D24),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF212B35),
    onSurfaceVariant = Color(0xFF9AA8B6),
    outline = Color(0xFF3A4652),
    outlineVariant = Color(0xFF2B3641),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Suppress("DEPRECATION")
private fun setLightSystemBars(window: Window, light: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (light) mask else 0, mask)
    } else {
        val view = window.decorView
        val lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val flags = view.systemUiVisibility
        view.systemUiVisibility = if (light) flags or lightFlags else flags and lightFlags.inv()
    }
}

@Composable
fun MisFinanzasTheme(
    darkTheme: Boolean,
    accent: AppAccent = AppAccent.TEAL,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            setLightSystemBars(window, !darkTheme)
        }
    }
    val base = if (darkTheme) DarkColors else LightColors
    val colors = base.copy(
        primary = Color(if (darkTheme) accent.darkPrimary else accent.lightPrimary),
        onPrimary = Color(if (darkTheme) accent.darkOnPrimary else accent.lightOnPrimary),
        primaryContainer = Color(if (darkTheme) accent.darkContainer else accent.lightContainer),
        onPrimaryContainer = Color(if (darkTheme) accent.darkOnContainer else accent.lightOnContainer),
    )
    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
