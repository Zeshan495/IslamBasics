package com.islambasics.app.core

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import android.graphics.Typeface as AndroidTypeface
import androidx.compose.ui.text.font.Typeface as ComposeTypeface

/**
 * Arabic (Amiri) and Urdu (Noto Nastaliq Urdu) fonts bundled in assets/fonts.
 * Falls back to the system font if a file is missing.
 */
object AppFonts {
    var arabic: FontFamily = FontFamily.Default
        private set
    var urdu: FontFamily = FontFamily.Default
        private set

    fun load(context: Context) {
        arabic = fromAsset(context, "fonts/Amiri-Regular.ttf") ?: FontFamily.Serif
        urdu = fromAsset(context, "fonts/NotoNastaliqUrdu.ttf") ?: FontFamily.Default
    }

    private fun fromAsset(context: Context, path: String): FontFamily? = try {
        FontFamily(ComposeTypeface(AndroidTypeface.createFromAsset(context.assets, path)))
    } catch (e: Exception) {
        null
    }
}
