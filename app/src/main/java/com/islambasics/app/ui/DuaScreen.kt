package com.islambasics.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.Categories
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.Dua
import com.islambasics.app.core.DuaLine
import com.islambasics.app.core.Lang
import com.islambasics.app.core.LocalReciter
import com.islambasics.app.core.Playing

/** Lines used for memorising; falls back to one line (Urdu-only duas such as niyyah). */
private fun memLines(dua: Dua): List<DuaLine> =
    dua.lines.ifEmpty { listOf(DuaLine(dua.arabic, dua.translit, dua.urdu)) }

private fun DuaLine.mainText(): String = if (arabic.isNotBlank()) arabic else urdu
private fun DuaLine.lang(): Lang = if (arabic.isNotBlank()) Lang.ARABIC else Lang.URDU

/** Which line of [duaId] is being spoken: whole-run key = id, single-line key = "id#i". */
private fun activeLine(p: Playing?, duaId: String): Int = when {
    p == null -> -1
    p.key == duaId -> p.lineIndex
    p.key.startsWith("$duaId#") -> p.key.substringAfterLast('#').toIntOrNull() ?: -1
    else -> -1
}

private fun isMine(p: Playing?, duaId: String) = p != null && (p.key == duaId || p.key.startsWith("$duaId#"))

/** Self-test masking: 0 show all, 1 hide every 2nd word, 2 only first word, 3 hide all. */
private fun maskLine(text: String, level: Int): String {
    if (level <= 0) return text
    val words = text.trim().split(Regex("\\s+"))
    return words.mapIndexed { i, w ->
        val hide = when (level) {
            1 -> i % 2 == 1
            2 -> i > 0
            else -> true
        }
        if (hide) "ـ".repeat(w.length.coerceIn(3, 8)) else w
    }.joinToString(" ")
}

private val HIDE_LEVELS = listOf("سب دکھائیں", "ہر دوسرا لفظ چھپائیں", "صرف پہلا لفظ", "سب چھپائیں")

@Composable
fun DuaScreen(duaId: String, startTab: Int, onBack: () -> Unit) {
    val dua = remember(duaId) { ContentRepository.dua(duaId) }
    if (dua == null) {
        FullScreenMessage("یہ دعا نہیں ملی", "Dua not found", onBack)
        return
    }
    val reciter = LocalReciter.current
    DisposableEffect(Unit) { onDispose { reciter.stop() } }
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    LaunchedEffect(tab) { reciter.stop() }

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader(dua.titleUr, dua.titleEn, onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = AppColors.CardWhite, contentColor = AppColors.Green) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("مکمل دعا") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("یاد کریں") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("خود کو آزمائیں") })
            }
            when (tab) {
                0 -> FullTab(dua, onMemorise = { tab = 1 })
                1 -> MemoriseTab(dua, onTest = { tab = 2 })
                else -> TestTab(dua)
            }
        }
    }
}

// ---------------------------------------------------------------- a) full view

@Composable
private fun FullTab(dua: Dua, onMemorise: () -> Unit) {
    val reciter = LocalReciter.current
    val playing by reciter.playing.collectAsState()
    val isPlaying = isMine(playing, dua.id)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { VoiceSetupBanner() }
        item {
            AppCard(highlight = isPlaying) {
                if (dua.whenUr.isNotBlank()) {
                    Pill("کب پڑھیں: " + dua.whenUr)
                    Spacer(Modifier.height(8.dp))
                }
                if (dua.hasArabic) {
                    ArabicText(dua.arabic, Modifier.fillMaxWidth(), size = 30.sp, color = if (isPlaying) AppColors.Green else AppColors.Ink)
                    if (dua.translit.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        LatinText(dua.translit, Modifier.fillMaxWidth(), size = 14.sp, italic = true, ltr = true, textAlign = TextAlign.Center)
                    }
                } else {
                    UrduText(dua.urdu, Modifier.fillMaxWidth(), size = 22.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayButton(isPlaying, onClick = { if (isPlaying) reciter.stop() else reciter.reciteDua(dua) }, label = "پوری دعا سنیں")
                    OutlinedButton(onClick = onMemorise) { Text("یاد کریں", color = AppColors.Green) }
                }
                Spacer(Modifier.height(4.dp))
                SpeedControl()
            }
        }
        if (dua.hasArabic && dua.urdu.isNotBlank()) {
            item {
                AppCard {
                    UrduText("اردو ترجمہ", size = 15.sp, bold = true, color = AppColors.Green)
                    UrduText(dua.urdu, size = 18.sp)
                }
            }
        }
        if (dua.virtueUr.isNotBlank()) {
            item {
                AppCard(container = AppColors.GoldSoft) {
                    UrduText("فضیلت", size = 15.sp, bold = true, color = AppColors.GoldDark)
                    UrduText(dua.virtueUr, size = 17.sp)
                }
            }
        }
        if (dua.english.isNotBlank()) {
            item {
                AppCard {
                    LatinText("English meaning", size = 12.sp, color = AppColors.Green, ltr = true, textAlign = TextAlign.Left)
                    LatinText(dua.english, Modifier.fillMaxWidth(), size = 15.sp, color = AppColors.Ink, ltr = true, textAlign = TextAlign.Left)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                UrduText("قسم: " + Categories.titleUr(dua.category), size = 13.sp, color = AppColors.Muted)
                if (dua.source.isNotBlank()) UrduText("حوالہ: " + dua.source, size = 13.sp, color = AppColors.Muted)
            }
        }
    }
}

// ---------------------------------------------------------------- b) memorise (listen & repeat)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemoriseTab(dua: Dua, onTest: () -> Unit) {
    val reciter = LocalReciter.current
    val playing by reciter.playing.collectAsState()
    val lines = remember(dua.id) { memLines(dua) }
    var repeatEach by rememberSaveable { mutableIntStateOf(3) }
    var runRepeat by remember { mutableIntStateOf(3) }
    val running = isMine(playing, dua.id)
    val active = activeLine(playing, dua.id)
    val listState = rememberLazyListState()
    val headerItems = 1

    LaunchedEffect(active) {
        if (active >= 0) listState.animateScrollToItem(active + headerItems)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AppCard(container = AppColors.GreenSoft) {
                UrduText("یاد کرنے کا طریقہ", size = 18.sp, bold = true, color = AppColors.Green)
                UrduText(
                    "۱۔ ہر سطر غور سے سنیں\n۲۔ وقفے میں اونچی آواز سے خود دہرائیں\n۳۔ سب سطریں ہو جائیں تو \"خود کو آزمائیں\" کھولیں",
                    size = 15.sp,
                )
                Spacer(Modifier.height(6.dp))
                UrduText("ہر سطر کتنی بار؟", size = 14.sp, color = AppColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5).forEach { n ->
                        FilterChip(
                            selected = repeatEach == n,
                            onClick = { repeatEach = n },
                            label = { Text("$n بار") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.Green,
                                selectedLabelColor = Color.White,
                                containerColor = AppColors.CardWhite,
                            ),
                        )
                    }
                }
                SpeedControl()
                Button(
                    onClick = {
                        if (running) {
                            reciter.stop()
                        } else {
                            runRepeat = repeatEach
                            reciter.speakLines(
                                dua.id,
                                lines.map { it.mainText() },
                                if (dua.hasArabic) Lang.ARABIC else Lang.URDU,
                                repeatEach,
                                1500L,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) AppColors.Warn else AppColors.Green),
                    contentPadding = PaddingValues(vertical = 10.dp),
                ) {
                    Icon(if (running) Icons.Filled.Stop else Icons.Filled.Headphones, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (running) "روکیں" else "سنیں اور دہرائیں")
                }
            }
        }
        itemsIndexed(lines) { i, line ->
            val isActive = i == active
            AppCard(highlight = isActive, container = if (isActive) AppColors.GoldSoft else AppColors.CardWhite) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(50))
                            .background(if (isActive) AppColors.Green else AppColors.CreamDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${i + 1}", fontSize = 13.sp, lineHeight = 15.sp, color = if (isActive) Color.White else AppColors.Green)
                    }
                    Spacer(Modifier.weight(1f))
                    if (isActive && playing != null) {
                        Pill("دہرائیں ${playing?.repetition ?: 1}/$runRepeat", bg = AppColors.Green, fg = Color.White)
                    }
                    IconButton(onClick = {
                        runRepeat = repeatEach
                        reciter.speakLines("${dua.id}#$i", listOf(line.mainText()), line.lang(), repeatEach, 1500L)
                    }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "یہ سطر سنیں", tint = AppColors.Green)
                    }
                }
                if (line.arabic.isNotBlank()) {
                    ArabicText(line.arabic, Modifier.fillMaxWidth(), size = if (isActive) 30.sp else 26.sp,
                        color = if (isActive) AppColors.GreenDark else AppColors.Ink)
                    if (line.translit.isNotBlank()) {
                        LatinText(line.translit, Modifier.fillMaxWidth(), italic = true, ltr = true, textAlign = TextAlign.Center)
                    }
                    if (line.urdu.isNotBlank()) {
                        UrduText(line.urdu, Modifier.fillMaxWidth(), size = 15.sp, color = AppColors.Muted, textAlign = TextAlign.Center)
                    }
                } else {
                    UrduText(line.urdu, Modifier.fillMaxWidth(), size = 20.sp, textAlign = TextAlign.Center)
                }
            }
        }
        item {
            OutlinedButton(onClick = onTest, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = AppColors.Green)
                Spacer(Modifier.width(8.dp))
                Text("اب خود کو آزمائیں", color = AppColors.Green)
            }
        }
    }
}

// ---------------------------------------------------------------- c) self-test (hide words)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TestTab(dua: Dua) {
    val reciter = LocalReciter.current
    val lines = remember(dua.id) { memLines(dua) }
    var level by rememberSaveable { mutableIntStateOf(1) }
    val revealed = remember(level) { mutableStateListOf<Int>() }
    val memorised = LearningProgress.isMemorised(dua.id)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AppCard(container = AppColors.GreenSoft) {
                UrduText("خود کو آزمائیں", size = 18.sp, bold = true, color = AppColors.Green)
                UrduText("چھپے ہوئے الفاظ زبانی پڑھیں۔ مدد چاہیے تو سطر پر ٹیپ کریں۔", size = 15.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HIDE_LEVELS.forEachIndexed { i, label ->
                        FilterChip(
                            selected = level == i,
                            onClick = { level = i },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.Green,
                                selectedLabelColor = Color.White,
                                containerColor = AppColors.CardWhite,
                            ),
                        )
                    }
                }
            }
        }
        itemsIndexed(lines) { i, line ->
            val shown = level == 0 || i in revealed
            val text = line.mainText()
            AppCard(onClick = {
                if (i in revealed) revealed.remove(i) else revealed.add(i)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (shown) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = AppColors.Muted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    UrduText(if (shown) "سطر ${i + 1}" else "سطر ${i + 1} — دکھانے کے لیے ٹیپ کریں", size = 12.sp, color = AppColors.Muted)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { reciter.speakLines("${dua.id}#$i", listOf(text), line.lang(), 1, 0L) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "سنیں", tint = AppColors.Green)
                    }
                }
                val display = if (shown) text else maskLine(text, level)
                if (line.arabic.isNotBlank()) ArabicText(display, Modifier.fillMaxWidth(), size = 28.sp)
                else UrduText(display, Modifier.fillMaxWidth(), size = 20.sp, textAlign = TextAlign.Center)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { level = if (level < HIDE_LEVELS.lastIndex) level + 1 else 1 },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = AppColors.Green)
                    Spacer(Modifier.width(6.dp))
                    Text(if (level < HIDE_LEVELS.lastIndex) "مشکل کریں" else "دوبارہ", color = AppColors.Green)
                }
                Button(
                    onClick = { LearningProgress.toggleMemorised(dua.id) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (memorised) AppColors.Done else AppColors.Green),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (memorised) "یاد ہے ✓" else "میں نے یاد کر لیا")
                }
            }
        }
        if (memorised) {
            item {
                UrduText(
                    "ماشاء اللہ! روزانہ ایک بار دہرائیں تاکہ یاد پکا رہے۔",
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppColors.GoldSoft).padding(12.dp),
                    size = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
