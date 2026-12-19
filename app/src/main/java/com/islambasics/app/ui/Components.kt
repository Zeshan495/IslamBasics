package com.islambasics.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.AppFonts
import com.islambasics.app.core.Dua
import com.islambasics.app.core.LocalReciter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------- text

@Composable
fun ArabicText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 28.sp,
    color: Color = AppColors.Ink,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = AppFonts.arabic,
            fontSize = size,
            lineHeight = size * 1.9f,
            color = color,
            textAlign = textAlign,
            textDirection = TextDirection.Rtl,
        ),
    )
}

@Composable
fun UrduText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 18.sp,
    color: Color = AppColors.Ink,
    textAlign: TextAlign = TextAlign.Start,
    bold: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = AppFonts.urdu,
            fontSize = size,
            lineHeight = size * 2.0f,
            color = color,
            textAlign = textAlign,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            textDirection = TextDirection.Rtl,
        ),
    )
}

/** Latin text (English sub-labels, transliteration). */
@Composable
fun LatinText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 13.sp,
    color: Color = AppColors.Muted,
    textAlign: TextAlign = TextAlign.Start,
    italic: Boolean = false,
    ltr: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontFamily = FontFamily.Default,
            fontSize = size,
            lineHeight = size * 1.4f,
            color = color,
            textAlign = textAlign,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
        ),
    )
}

// ---------------------------------------------------------------- decoration

/** 8-point Islamic star (two overlapping squares), drawn with Canvas. */
@Composable
fun EightPointStar(modifier: Modifier, color: Color, outline: Boolean = false) {
    Canvas(modifier) {
        val c = center
        val outer = size.minDimension / 2f
        val inner = outer * 0.76f
        val path = Path()
        for (k in 0 until 16) {
            val ang = -PI / 2 + k * PI / 8
            val r = if (k % 2 == 0) outer else inner
            val x = c.x + (r * cos(ang)).toFloat()
            val y = c.y + (r * sin(ang)).toFloat()
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (outline) drawPath(path, color, style = Stroke(width = outer * 0.09f))
        else drawPath(path, color)
        drawCircle(color.copy(alpha = color.alpha * 0.5f), outer * 0.18f, Offset(c.x, c.y))
    }
}

/** Green gradient top bar with a gold star; handles the status-bar inset. */
@Composable
fun AppHeader(
    titleUr: String,
    subtitleEn: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(AppColors.Green, AppColors.GreenDark)))
    ) {
        EightPointStar(
            Modifier.align(Alignment.CenterEnd).padding(end = 40.dp).size(84.dp),
            Color.White.copy(alpha = 0.06f),
        )
        Row(
            Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "واپس", tint = Color.White)
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                UrduText(titleUr, size = 19.sp, color = Color.White, bold = true, maxLines = 1)
                if (!subtitleEn.isNullOrBlank()) {
                    LatinText(subtitleEn, size = 11.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }
            actions()
            EightPointStar(Modifier.padding(horizontal = 12.dp).size(24.dp), AppColors.Gold)
        }
    }
}

@Composable
fun SectionTitle(ur: String, en: String? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        EightPointStar(Modifier.size(16.dp), AppColors.GoldDark)
        Spacer(Modifier.width(8.dp))
        Column {
            UrduText(ur, size = 18.sp, color = AppColors.Green, bold = true)
            if (en != null) LatinText(en, size = 11.sp)
        }
    }
}

/** White rounded card; clickable when [onClick] is given. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlight: Boolean = false,
    container: Color = AppColors.CardWhite,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val clickMod = if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
    Card(
        modifier = modifier.fillMaxWidth().then(clickMod),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = AppColors.Ink),
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlight) 4.dp else 1.dp),
        border = BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) AppColors.Gold else AppColors.Line),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** Small rounded label, e.g. "3 بار". */
@Composable
fun Pill(text: String, bg: Color = AppColors.GoldSoft, fg: Color = Color(0xFF5A4300), modifier: Modifier = Modifier) {
    Surface(color = bg, contentColor = fg, shape = RoundedCornerShape(50), modifier = modifier) {
        UrduText(text, size = 13.sp, color = fg, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
    }
}

@Composable
fun EmptyMessage(ur: String, en: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EightPointStar(Modifier.size(56.dp), AppColors.Gold)
        Spacer(Modifier.height(12.dp))
        UrduText(ur, textAlign = TextAlign.Center, color = AppColors.Muted)
        LatinText(en, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- audio

/** Shown when no Arabic TTS voice is installed. */
@Composable
fun VoiceSetupBanner(modifier: Modifier = Modifier) {
    val reciter = LocalReciter.current
    val arabicOk by reciter.arabicAvailable.collectAsState()
    if (arabicOk) return
    AppCard(modifier = modifier, container = AppColors.GoldSoft, highlight = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = AppColors.Green, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                UrduText("آواز کی ترتیب", size = 17.sp, bold = true, color = AppColors.Green)
                LatinText("Voice setup")
            }
        }
        UrduText(
            "دعائیں سننے کے لیے فون میں عربی آواز ضروری ہے۔ نیچے بٹن دبائیں، Google Text-to-speech میں \"Arabic\" (اور \"Urdu\") آواز ڈاؤن لوڈ کریں، پھر ایپ دوبارہ کھولیں۔",
            size = 15.sp,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { reciter.openVoiceInstaller() }) {
            Text("عربی آواز انسٹال کریں")
        }
    }
}

/** Speed slider (0.5 .. 1.2) labelled آہستہ / تیز. */
@Composable
fun SpeedControl(modifier: Modifier = Modifier) {
    val reciter = LocalReciter.current
    val rate by reciter.rate.collectAsState()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        UrduText("آہستہ", size = 14.sp, color = AppColors.Muted)
        Slider(
            value = rate.coerceIn(0.5f, 1.2f),
            onValueChange = { reciter.setRate(it) },
            valueRange = 0.5f..1.2f,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = AppColors.Green, activeTrackColor = AppColors.Green),
        )
        UrduText("تیز", size = 14.sp, color = AppColors.Muted)
    }
}

/** Big ▶ / ■ button. */
@Composable
fun PlayButton(playing: Boolean, onClick: () -> Unit, label: String = "سنیں", modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (playing) AppColors.Warn else AppColors.Green,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(if (playing) "روکیں" else label)
    }
}

/**
 * A dua card used inside the step player: Arabic, transliteration, Urdu meaning,
 * with Listen and Memorise buttons.
 */
@Composable
fun DuaCard(
    dua: Dua,
    onOpen: () -> Unit,
    onMemorise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reciter = LocalReciter.current
    val playing by reciter.playing.collectAsState()
    val isPlaying = playing?.key == dua.id
    val memorised = LearningProgress.isMemorised(dua.id)
    AppCard(modifier = modifier, onClick = onOpen, highlight = isPlaying) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                UrduText(dua.titleUr, size = 17.sp, bold = true, color = AppColors.Green)
                if (dua.titleEn.isNotBlank()) LatinText(dua.titleEn, size = 11.sp)
            }
            if (memorised) Icon(Icons.Filled.CheckCircle, contentDescription = "یاد ہے", tint = AppColors.Done)
        }
        Spacer(Modifier.height(6.dp))
        if (dua.hasArabic) {
            ArabicText(dua.arabic, Modifier.fillMaxWidth(), size = 26.sp, color = if (isPlaying) AppColors.Green else AppColors.Ink)
            if (dua.translit.isNotBlank()) {
                LatinText(dua.translit, Modifier.fillMaxWidth(), italic = true, ltr = true, textAlign = TextAlign.Center)
            }
            if (dua.urdu.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppColors.Cream).padding(10.dp)) {
                    UrduText("ترجمہ: " + dua.urdu, size = 16.sp)
                }
            }
        } else {
            UrduText(dua.urdu, Modifier.fillMaxWidth(), size = 19.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayButton(isPlaying, onClick = { if (isPlaying) reciter.stop() else reciter.reciteDua(dua) })
            OutlinedButton(onClick = onMemorise, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                Icon(Icons.Filled.School, contentDescription = null, tint = AppColors.Green)
                Spacer(Modifier.width(6.dp))
                Text("یاد کریں", color = AppColors.Green)
            }
        }
    }
}

@Composable
fun FullScreenMessage(ur: String, en: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(AppColors.Cream)) {
        AppHeader("اسلام کی بنیادی باتیں", "Islam Basics", onBack)
        EmptyMessage(ur, en)
    }
}
