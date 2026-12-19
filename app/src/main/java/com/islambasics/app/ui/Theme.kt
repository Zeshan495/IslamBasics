package com.islambasics.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.AppFonts

/** App palette: deep green + gold on warm cream. */
object AppColors {
    val Green = Color(0xFF0F4C3A)
    val GreenDark = Color(0xFF0A3628)
    val GreenLight = Color(0xFF2A7A5E)
    val GreenSoft = Color(0xFFDCEDE5)
    val Gold = Color(0xFFE9C46A)
    val GoldDark = Color(0xFFB8892B)
    val GoldSoft = Color(0xFFF8EDCB)
    val Cream = Color(0xFFFBF7EE)
    val CreamDeep = Color(0xFFF3ECDC)
    val CardWhite = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1F2A26)
    val Muted = Color(0xFF66736E)
    val Line = Color(0xFFE6DFCF)
    val Done = Color(0xFF2E8B57)
    val Warn = Color(0xFFB5542F)
}

/** Simple in-memory learning state (resets when the app process ends). */
object LearningProgress {
    /** topicId -> indices of steps the user has seen. */
    val viewed = mutableStateMapOf<String, Set<Int>>()

    /** Dua ids the user marked as memorised. */
    val memorised = mutableStateListOf<String>()

    /** Extra text scale chosen in-app (1.0 / 1.15 / 1.3). */
    var textScale by mutableFloatStateOf(1f)

    fun markViewed(topicId: String, index: Int) {
        val cur = viewed[topicId] ?: emptySet()
        if (index !in cur) viewed[topicId] = cur + index
    }

    fun viewedCount(topicId: String): Int = viewed[topicId]?.size ?: 0

    fun isMemorised(id: String): Boolean = id in memorised

    fun toggleMemorised(id: String) {
        if (id in memorised) memorised.remove(id) else memorised.add(id)
    }

    fun cycleTextScale() {
        textScale = when {
            textScale < 1.1f -> 1.15f
            textScale < 1.25f -> 1.3f
            else -> 1f
        }
    }
}

private fun TextStyle.urdu(): TextStyle =
    copy(fontFamily = AppFonts.urdu, lineHeight = (fontSize.value * 1.9f).sp)

@Composable
fun IslamTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = AppColors.Green,
        onPrimary = Color.White,
        primaryContainer = AppColors.GreenSoft,
        onPrimaryContainer = AppColors.GreenDark,
        secondary = AppColors.Gold,
        onSecondary = Color(0xFF3B2F00),
        secondaryContainer = AppColors.GoldSoft,
        onSecondaryContainer = Color(0xFF3B2F00),
        tertiary = AppColors.GreenLight,
        onTertiary = Color.White,
        background = AppColors.Cream,
        onBackground = AppColors.Ink,
        surface = AppColors.Cream,
        onSurface = AppColors.Ink,
        surfaceVariant = AppColors.CreamDeep,
        onSurfaceVariant = AppColors.Muted,
        outline = AppColors.Line,
        outlineVariant = AppColors.Line,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFDFAF3),
        surfaceContainer = AppColors.CreamDeep,
        surfaceContainerHigh = Color(0xFFEFE7D5),
        surfaceContainerHighest = Color(0xFFEAE1CC),
    )
    val typography = remember(AppFonts.urdu) {
        val b = Typography()
        Typography(
            displayLarge = b.displayLarge.urdu(),
            displayMedium = b.displayMedium.urdu(),
            displaySmall = b.displaySmall.urdu(),
            headlineLarge = b.headlineLarge.urdu(),
            headlineMedium = b.headlineMedium.urdu(),
            headlineSmall = b.headlineSmall.urdu(),
            titleLarge = b.titleLarge.urdu(),
            titleMedium = b.titleMedium.urdu(),
            titleSmall = b.titleSmall.urdu(),
            bodyLarge = b.bodyLarge.urdu(),
            bodyMedium = b.bodyMedium.urdu(),
            bodySmall = b.bodySmall.urdu(),
            labelLarge = b.labelLarge.urdu(),
            labelMedium = b.labelMedium.urdu(),
            labelSmall = b.labelSmall.urdu(),
        )
    }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
