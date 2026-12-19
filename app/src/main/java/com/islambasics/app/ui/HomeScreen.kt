package com.islambasics.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.islambasics.app.core.UpdateState
import com.islambasics.app.core.Updater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.Topic

@Composable
fun HomeScreen(onTopic: (String) -> Unit, onDuas: () -> Unit, onTasbeeh: () -> Unit, onSettings: () -> Unit, onQibla: () -> Unit) {
    val topics = remember { ContentRepository.topics }
    val duaCount = remember { ContentRepository.duas.size }
    // First topic that is not finished = recommended next lesson.
    val nextIndex = topics.indexOfFirst { LearningProgress.viewedCount(it.id) < it.steps.size }

    LazyColumn(Modifier.fillMaxSize()) {
        item { HomeHeader(onSettings) }
        item { UpdateBanner(onSettings) }
        item {
            AppCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = onQibla, container = AppColors.GreenSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Green),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = AppColors.Gold, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        UrduText("قبلہ رخ معلوم کریں", size = 19.sp, bold = true, color = AppColors.Green)
                        UrduText("GPS اور کمپاس سے خانہ کعبہ کی درست سمت", size = 14.sp, color = AppColors.Muted)
                        LatinText("Qibla finder", size = 11.sp)
                    }
                }
            }
        }
        item { VoiceSetupBanner(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
        item {
            SectionTitle(
                "سیکھنے کا راستہ — ترتیب سے سیکھیں",
                "Learning path — follow the numbers in order",
                Modifier.padding(horizontal = 16.dp),
            )
        }
        if (topics.isEmpty()) {
            item { EmptyMessage("ابھی کوئی سبق موجود نہیں", "No lessons found in app content") }
        }
        itemsIndexed(topics) { i, topic ->
            PathItem(
                number = i + 1,
                topic = topic,
                isLast = i == topics.lastIndex,
                isNext = i == nextIndex,
                onClick = { onTopic(topic.id) },
            )
        }
        item {
            SectionTitle("${topics.size + 1}۔ دعائیں اور کلمے یاد کریں", "Duas & Kalimas — memorise by voice", Modifier.padding(horizontal = 16.dp))
        }
        item {
            val done = LearningProgress.memorised.size
            AppCard(Modifier.padding(horizontal = 16.dp), onClick = onDuas, container = AppColors.GreenSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Green),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = AppColors.Gold, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        UrduText("دعائیں یاد کریں", size = 19.sp, bold = true, color = AppColors.Green)
                        UrduText("سنیں، دہرائیں، اور خود کو آزمائیں", size = 14.sp, color = AppColors.Muted)
                        LatinText("$duaCount duas · $done memorised", size = 11.sp)
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            AppCard(Modifier.padding(horizontal = 16.dp), onClick = onTasbeeh, container = AppColors.GoldSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Gold),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, tint = AppColors.GreenDark, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        UrduText("تسبیح", size = 19.sp, bold = true, color = AppColors.Green)
                        UrduText("اللہ، استغفار، کلمہ، درود اور مزید — گنتی کے ساتھ", size = 14.sp, color = AppColors.Muted)
                        LatinText("Digital tasbeeh counter", size = 11.sp)
                    }
                }
            }
        }
        item {
            UrduText(
                "روزانہ تھوڑا سیکھیں اور ہر دعا کو آواز کے ساتھ دہرائیں — اس طرح جلدی یاد ہوتا ہے۔",
                Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(),
                size = 14.sp,
                color = AppColors.Muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeHeader(onSettings: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(AppColors.Green, AppColors.GreenDark)))
    ) {
        EightPointStar(Modifier.align(Alignment.TopStart).padding(8.dp).size(120.dp), Color.White.copy(alpha = 0.05f))
        EightPointStar(Modifier.align(Alignment.BottomEnd).padding(12.dp).size(90.dp), AppColors.Gold.copy(alpha = 0.12f), outline = true)
        Column(
            Modifier.statusBarsPadding().fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EightPointStar(Modifier.size(26.dp), AppColors.Gold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { LearningProgress.cycleTextScale() }) {
                    Icon(Icons.Filled.FormatSize, contentDescription = "حروف کا سائز", tint = Color.White)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "ترتیبات", tint = Color.White)
                }
            }
            ArabicText("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ", size = 30.sp, color = AppColors.Gold)
            UrduText("اسلام کی بنیادی باتیں", size = 24.sp, color = Color.White, bold = true, textAlign = TextAlign.Center)
            UrduText(
                "وضو، غسل، نماز، جنازہ، عید، روزہ، عمرہ اور حج — آسان طریقے سے، تصویر اور آواز کے ساتھ",
                size = 14.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            LatinText("Islam Basics · Learn step by step", size = 11.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PathItem(number: Int, topic: Topic, isLast: Boolean, isNext: Boolean, onClick: () -> Unit) {
    val total = topic.steps.size
    val seen = LearningProgress.viewedCount(topic.id).coerceAtMost(total)
    val done = total > 0 && seen >= total
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp)) {
        // Numbered star + connector line = "path"
        Column(Modifier.width(52.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                EightPointStar(Modifier.fillMaxSize(), if (done) AppColors.Gold else AppColors.Green)
                Text(
                    text = number.toString(),
                    color = if (done) AppColors.GreenDark else Color.White,
                    fontSize = 16.sp,
                    lineHeight = 18.sp,
                )
            }
            if (!isLast) {
                Box(Modifier.width(3.dp).weight(1f).background(AppColors.Gold.copy(alpha = 0.6f)))
            }
        }
        Spacer(Modifier.width(8.dp))
        AppCard(Modifier.padding(bottom = 12.dp), onClick = onClick, highlight = isNext) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    UrduText(topic.titleUr, size = 19.sp, bold = true, color = AppColors.Green)
                    LatinText(topic.titleEn, size = 11.sp)
                }
                if (done) Icon(Icons.Filled.CheckCircle, contentDescription = "مکمل", tint = AppColors.Done)
                else if (isNext) Pill(if (seen == 0) "یہاں سے شروع کریں" else "جاری رکھیں")
            }
            if (topic.subtitleUr.isNotBlank()) UrduText(topic.subtitleUr, size = 14.sp, color = AppColors.Muted)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else seen.toFloat() / total },
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = AppColors.Gold,
                    trackColor = AppColors.CreamDeep,
                )
                UrduText("$seen / $total مراحل", size = 12.sp, color = AppColors.Muted)
            }
        }
    }
}

/** Shown on Home when a newer version exists on GitHub. */
@Composable
private fun UpdateBanner(onOpen: () -> Unit) {
    val state by Updater.state.collectAsState()
    val available = state as? UpdateState.Available ?: return
    AppCard(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = onOpen,
        highlight = true,
        container = AppColors.GoldSoft,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = AppColors.Green, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                UrduText("نیا ورژن ${available.release.version} دستیاب ہے", size = 16.sp, bold = true, color = AppColors.Green)
                UrduText("اپڈیٹ کرنے کے لیے یہاں ٹیپ کریں", size = 13.sp, color = AppColors.Muted)
            }
        }
    }
}
