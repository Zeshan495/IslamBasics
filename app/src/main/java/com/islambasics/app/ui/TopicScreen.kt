package com.islambasics.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.InfoTable
import com.islambasics.app.core.LocalReciter
import com.islambasics.app.core.PoseFigure
import com.islambasics.app.core.Poses
import com.islambasics.app.core.Topic
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TopicScreen(
    topicId: String,
    onBack: () -> Unit,
    onOpenDua: (String) -> Unit,
    onMemorise: (String) -> Unit,
    onNextTopic: (String) -> Unit,
) {
    val topic = remember(topicId) { ContentRepository.topic(topicId) }
    if (topic == null) {
        FullScreenMessage("یہ سبق نہیں ملا", "Lesson not found", onBack)
        return
    }
    val reciter = LocalReciter.current
    DisposableEffect(Unit) { onDispose { reciter.stop() } }

    val steps = topic.steps
    val nextTopic = remember(topicId) {
        val all = ContentRepository.topics
        all.getOrNull(all.indexOfFirst { it.id == topicId } + 1)
    }
    var tab by rememberSaveable { mutableIntStateOf(if (steps.isEmpty()) 1 else 0) }
    var autoPlay by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val settled = pagerState.settledPage

    // Mark progress, stop old audio, and run "auto play" for the settled step.
    LaunchedEffect(settled, autoPlay, tab) {
        if (steps.isEmpty()) return@LaunchedEffect
        LearningProgress.markViewed(topic.id, settled)
        reciter.stop()
        if (!autoPlay || tab != 0) return@LaunchedEffect
        delay(1000) // let the figure move into the new pose
        val duas = ContentRepository.duasFor(steps[settled])
        if (duas.isEmpty()) {
            delay(4000)
        } else {
            for (d in duas) {
                reciter.reciteDua(d)
                delay(300)
                withTimeoutOrNull(120_000L) { reciter.playing.first { it == null } }
                delay(700)
            }
            delay(1500)
        }
        if (settled >= steps.lastIndex) {
            autoPlay = false
            return@LaunchedEffect
        }
        pagerState.animateScrollToPage(settled + 1)
    }

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader(topic.titleUr, topic.titleEn, onBack) },
        bottomBar = {
            if (tab == 0 && steps.isNotEmpty()) {
                StepControls(
                    pagerState = pagerState,
                    autoPlay = autoPlay,
                    onToggleAuto = { autoPlay = !autoPlay },
                    onPrev = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    onNext = {
                        if (pagerState.currentPage >= steps.lastIndex) {
                            autoPlay = false
                            tab = 1
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = AppColors.CardWhite, contentColor = AppColors.Green) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("طریقہ") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("مسائل و معلومات") })
            }
            if (tab == 0 && steps.isNotEmpty()) {
                val page = pagerState.currentPage
                Column(Modifier.fillMaxWidth().background(AppColors.CardWhite).padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UrduText("مرحلہ ${page + 1} / ${steps.size}", size = 15.sp, bold = true, color = AppColors.Green)
                        Spacer(Modifier.weight(1f))
                        if (autoPlay) Pill("خودکار چل رہا ہے", bg = AppColors.GreenSoft, fg = AppColors.Green)
                    }
                    LinearProgressIndicator(
                        progress = { (page + 1).toFloat() / steps.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = AppColors.Gold,
                        trackColor = AppColors.CreamDeep,
                    )
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
                    StepPage(
                        topic = topic,
                        index = index,
                        settledIndex = settled,
                        onOpenDua = onOpenDua,
                        onMemorise = onMemorise,
                    )
                }
            } else {
                NotesTab(topic, nextTopic, onNextTopic)
            }
        }
    }
}

@Composable
private fun StepPage(
    topic: Topic,
    index: Int,
    settledIndex: Int,
    onOpenDua: (String) -> Unit,
    onMemorise: (String) -> Unit,
) {
    val step = topic.steps[index]
    // While a page slides in it keeps the previous pose, then animates into its own.
    val pose = if (index == settledIndex) step.pose else topic.steps.getOrNull(settledIndex)?.pose ?: step.pose
    val duas = remember(step) { ContentRepository.duasFor(step) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (index == 0 && topic.introUr.isNotBlank()) {
            AppCard(container = AppColors.GreenSoft) {
                UrduText("تعارف", size = 15.sp, bold = true, color = AppColors.Green)
                UrduText(topic.introUr, size = 15.sp)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AppColors.CardWhite)
                .border(1.dp, AppColors.Line, RoundedCornerShape(24.dp)),
        ) {
            PoseFigure(pose = pose, modifier = Modifier.fillMaxSize().padding(8.dp))
            val label = Poses.labelUr(step.pose)
            if (label.isNotBlank()) {
                Pill(label, bg = AppColors.Green, fg = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(AppColors.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text((index + 1).toString(), color = AppColors.GreenDark, fontSize = 15.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                UrduText(step.titleUr, size = 21.sp, bold = true, color = AppColors.Green)
                if (step.titleEn.isNotBlank()) LatinText(step.titleEn, size = 12.sp)
            }
        }
        if (step.instructionUr.isNotBlank()) UrduText(step.instructionUr, size = 18.sp)
        if (step.repeatUr.isNotBlank()) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(AppColors.GoldSoft).padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Repeat, contentDescription = null, tint = AppColors.GoldDark, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                UrduText(step.repeatUr, size = 14.sp, color = Color(0xFF5A4300))
            }
        }
        if (step.instructionEn.isNotBlank()) {
            LatinText(step.instructionEn, Modifier.fillMaxWidth(), size = 12.sp, ltr = true, textAlign = TextAlign.Left)
        }
        if (duas.isNotEmpty()) {
            SectionTitle("اس مرحلے میں پڑھیں", "Recite in this step")
            duas.forEach { d ->
                DuaCard(d, onOpen = { onOpenDua(d.id) }, onMemorise = { onMemorise(d.id) })
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StepControls(
    pagerState: PagerState,
    autoPlay: Boolean,
    onToggleAuto: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val page = pagerState.currentPage
    val last = page >= pagerState.pageCount - 1
    Surface(color = AppColors.CardWhite, shadowElevation = 10.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onPrev,
                enabled = page > 0,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("پچھلا")
            }
            Button(
                onClick = onToggleAuto,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (autoPlay) AppColors.Gold else AppColors.GreenSoft,
                    contentColor = AppColors.GreenDark,
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Icon(if (autoPlay) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("خودکار")
            }
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(if (last) "مسائل" else "اگلا")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun NotesTab(topic: Topic, nextTopic: Topic?, onNextTopic: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (topic.introUr.isNotBlank()) {
            AppCard(container = AppColors.GreenSoft) {
                UrduText("تعارف", size = 16.sp, bold = true, color = AppColors.Green)
                UrduText(topic.introUr, size = 16.sp)
            }
        }
        topic.table?.let { table ->
            if (table.rows.isNotEmpty()) {
                SectionTitle("جدول", "Table")
                InfoTableView(table)
            }
        }
        if (topic.notesUr.isNotEmpty()) {
            SectionTitle("اہم مسائل", "Important rulings")
            AppCard {
                topic.notesUr.forEachIndexed { i, note ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        EightPointStar(Modifier.padding(top = 12.dp).size(12.dp), AppColors.GoldDark)
                        Spacer(Modifier.width(8.dp))
                        UrduText(note, Modifier.weight(1f), size = 16.sp)
                    }
                    if (i < topic.notesUr.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Line))
                    }
                }
            }
        }
        if (topic.source.isNotBlank()) {
            UrduText("حوالہ: " + topic.source, size = 13.sp, color = AppColors.Muted)
        }
        if (topic.table == null && topic.notesUr.isEmpty() && topic.introUr.isBlank()) {
            EmptyMessage("اس سبق کے مسائل جلد شامل ہوں گے", "Notes coming soon")
        }
        if (nextTopic != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onNextTopic(nextTopic.id) },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                Text("اگلا سبق: " + nextTopic.titleUr)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** RTL table (e.g. rakat table): green header row, zebra rows. */
@Composable
fun InfoTableView(table: InfoTable) {
    val cols = maxOf(table.headersUr.size, table.rows.maxOfOrNull { it.size } ?: 0)
    if (cols == 0) return
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.Line, RoundedCornerShape(16.dp)),
    ) {
        if (table.headersUr.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().background(AppColors.Green)) {
                for (c in 0 until cols) {
                    UrduText(
                        table.headersUr.getOrElse(c) { "" },
                        Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 6.dp),
                        size = 14.sp,
                        color = Color.White,
                        bold = true,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        table.rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().background(if (r % 2 == 0) AppColors.CardWhite else AppColors.Cream)) {
                for (c in 0 until cols) {
                    UrduText(
                        row.getOrElse(c) { "" },
                        Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp),
                        size = 14.sp,
                        color = if (c == 0) AppColors.Green else AppColors.Ink,
                        bold = c == 0,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
