package com.islambasics.app.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.Dua
import com.islambasics.app.core.Lang
import com.islambasics.app.core.LocalReciter

/** Saves tasbeeh counts on the phone so they survive closing the app. */
private class TasbeehStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("tasbeeh", Context.MODE_PRIVATE)
    fun count(id: String) = prefs.getInt("count_$id", 0)
    fun total(id: String) = prefs.getInt("total_$id", 0)
    fun target(id: String, default: Int) = prefs.getInt("target_$id", default)
    fun save(id: String, count: Int, total: Int, target: Int) {
        prefs.edit().putInt("count_$id", count).putInt("total_$id", total).putInt("target_$id", target).apply()
    }
}

private val TARGETS = listOf(33, 100, 0) // 0 = no limit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbeehScreen(onBack: () -> Unit, onOpenDua: (String) -> Unit) {
    val adhkar = remember { ContentRepository.duasInCategory("tasbeeh") }
    if (adhkar.isEmpty()) {
        FullScreenMessage("تسبیحات موجود نہیں", "No tasbeeh found", onBack)
        return
    }
    val context = LocalContext.current
    val store = remember { TasbeehStore(context) }
    val reciter = LocalReciter.current
    val haptic = LocalHapticFeedback.current
    DisposableEffect(Unit) { onDispose { reciter.stop() } }

    var selectedId by rememberSaveable { mutableStateOf(adhkar.first().id) }
    val dua: Dua = adhkar.firstOrNull { it.id == selectedId } ?: adhkar.first()
    val defaultTarget = if (dua.count > 0) dua.count else 100

    var count by remember(dua.id) { mutableIntStateOf(store.count(dua.id)) }
    var total by remember(dua.id) { mutableIntStateOf(store.total(dua.id)) }
    var target by remember(dua.id) { mutableIntStateOf(store.target(dua.id, defaultTarget)) }
    var voiceOnTap by rememberSaveable { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val playing by reciter.playing.collectAsState()
    val isPlaying = playing?.key == dua.id

    fun tap() {
        count += 1
        total += 1
        val completed = target > 0 && count % target == 0
        haptic.performHapticFeedback(if (completed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        store.save(dua.id, count, total, target)
        if (voiceOnTap) {
            if (dua.hasArabic) reciter.speak(dua.id, dua.arabic, Lang.ARABIC) else reciter.speak(dua.id, dua.urdu, Lang.URDU)
        }
    }

    val inRound = if (target > 0) count % target else count
    val rounds = if (target > 0) count / target else 0
    val progress by animateFloatAsState(
        targetValue = if (target > 0) inRound.toFloat() / target else 0f,
        animationSpec = tween(250),
        label = "ring",
    )

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader("تسبیح", "Tasbeeh counter", onBack) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---- choose dhikr
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(adhkar, key = { it.id }) { d ->
                    FilterChip(
                        selected = d.id == dua.id,
                        onClick = { reciter.stop(); selectedId = d.id },
                        label = { Text(d.titleUr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.Green,
                            selectedLabelColor = Color.White,
                            containerColor = AppColors.CardWhite,
                            labelColor = AppColors.Green,
                        ),
                    )
                }
            }

            // ---- the dhikr text
            AppCard(Modifier.padding(horizontal = 16.dp), highlight = isPlaying) {
                if (dua.hasArabic) {
                    ArabicText(dua.arabic, Modifier.fillMaxWidth(), size = 32.sp, color = AppColors.GreenDark)
                    if (dua.translit.isNotBlank()) {
                        LatinText(dua.translit, Modifier.fillMaxWidth(), size = 13.sp, italic = true, ltr = true, textAlign = TextAlign.Center)
                    }
                }
                if (dua.urdu.isNotBlank()) {
                    UrduText(dua.urdu, Modifier.fillMaxWidth(), size = 16.sp, color = AppColors.Muted, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayButton(isPlaying, onClick = { if (isPlaying) reciter.stop() else reciter.reciteDua(dua) })
                    OutlinedButton(onClick = { onOpenDua(dua.id) }) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = AppColors.Green)
                        Spacer(Modifier.width(6.dp))
                        Text("فضیلت و تفصیل", color = AppColors.Green)
                    }
                }
            }

            // ---- target
            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UrduText("ہدف:", size = 14.sp, color = AppColors.Muted)
                TARGETS.forEach { t ->
                    FilterChip(
                        selected = target == t,
                        onClick = { target = t; store.save(dua.id, count, total, target) },
                        label = { Text(if (t == 0) "∞" else t.toString()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.Gold,
                            selectedLabelColor = AppColors.GreenDark,
                            containerColor = AppColors.CardWhite,
                        ),
                    )
                }
            }

            // ---- big tap counter
            Box(
                Modifier
                    .padding(vertical = 16.dp)
                    .size(260.dp)
                    .clip(CircleShape)
                    .background(AppColors.Green)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { tap() },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                    val stroke = size.minDimension * 0.06f
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, Offset(inset, inset), arcSize,
                        style = Stroke(width = stroke))
                    drawArc(AppColors.Gold, -90f, 360f * progress, false, Offset(inset, inset), arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(inRound.toString(), color = Color.White, fontSize = 64.sp, lineHeight = 70.sp)
                    if (target > 0) {
                        Text("/ $target", color = AppColors.Gold, fontSize = 18.sp, lineHeight = 22.sp)
                    }
                    UrduText("یہاں ٹیپ کریں", size = 13.sp, color = Color.White.copy(alpha = 0.75f))
                }
            }

            // ---- stats
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatBox("دور مکمل", rounds.toString(), Modifier.weight(1f))
                StatBox("اس بار", count.toString(), Modifier.weight(1f))
                StatBox("کل تعداد", total.toString(), Modifier.weight(1f))
            }

            // ---- controls
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = { voiceOnTap = !voiceOnTap }, modifier = Modifier.weight(1f)) {
                    Icon(if (voiceOnTap) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, contentDescription = null, tint = AppColors.Green)
                    Spacer(Modifier.width(6.dp))
                    Text(if (voiceOnTap) "آواز: آن" else "آواز: آف", color = AppColors.Green)
                }
                OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = AppColors.Warn)
                    Spacer(Modifier.width(6.dp))
                    Text("نئے سرے سے", color = AppColors.Warn)
                }
            }
            if (dua.virtueUr.isNotBlank()) {
                AppCard(Modifier.padding(horizontal = 16.dp), container = AppColors.GoldSoft) {
                    UrduText("فضیلت", size = 15.sp, bold = true, color = AppColors.GoldDark)
                    UrduText(dua.virtueUr, size = 15.sp)
                    if (dua.source.isNotBlank()) LatinText(dua.source, size = 11.sp, ltr = true)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("گنتی صفر کریں؟") },
            text = { Text("اس تسبیح کی موجودہ گنتی صفر ہو جائے گی۔ کل تعداد محفوظ رہے گی۔") },
            confirmButton = {
                TextButton(onClick = {
                    count = 0
                    store.save(dua.id, count, total, target)
                    confirmReset = false
                }) { Text("ہاں، صفر کریں") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("رہنے دیں") }
            },
        )
    }
}

@Composable
private fun StatBox(labelUr: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(AppColors.CardWhite)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = AppColors.Green, fontSize = 22.sp, lineHeight = 26.sp)
        UrduText(labelUr, size = 12.sp, color = AppColors.Muted)
    }
}
