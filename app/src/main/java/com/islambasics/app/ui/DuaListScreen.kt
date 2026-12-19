package com.islambasics.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.Categories
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.Dua
import com.islambasics.app.core.LocalReciter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaListScreen(onBack: () -> Unit, onOpenDua: (String) -> Unit) {
    val reciter = LocalReciter.current
    DisposableEffect(Unit) { onDispose { reciter.stop() } }
    val categories = remember { ContentRepository.categories() }
    var selected by rememberSaveable { mutableStateOf("") } // "" = all
    val list: List<Dua> = remember(selected) {
        if (selected.isEmpty()) ContentRepository.duas else ContentRepository.duasInCategory(selected)
    }
    val total = ContentRepository.duas.size
    val done = LearningProgress.memorised.size

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader("دعائیں اور کلمے", "Duas & Kalimas · $done / $total memorised", onBack) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selected.isEmpty(),
                            onClick = { selected = "" },
                            label = { Text("سب") },
                            colors = chipColors(),
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selected == cat,
                            onClick = { selected = cat },
                            label = { Text(Categories.titleUr(cat)) },
                            colors = chipColors(),
                        )
                    }
                }
            }
            item { VoiceSetupBanner(Modifier.padding(horizontal = 16.dp)) }
            if (list.isEmpty()) {
                item { EmptyMessage("ابھی کوئی دعا موجود نہیں", "No duas found") }
            }
            items(list, key = { it.id }) { dua ->
                DuaListItem(dua, onClick = { onOpenDua(dua.id) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = AppColors.Green,
    selectedLabelColor = androidx.compose.ui.graphics.Color.White,
    containerColor = AppColors.CardWhite,
    labelColor = AppColors.Green,
)

@Composable
private fun DuaListItem(dua: Dua, onClick: () -> Unit) {
    val reciter = LocalReciter.current
    val playing by reciter.playing.collectAsState()
    val isPlaying = playing?.key == dua.id
    val memorised = LearningProgress.isMemorised(dua.id)
    AppCard(Modifier.padding(horizontal = 16.dp), onClick = onClick, highlight = isPlaying) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UrduText(dua.titleUr, size = 17.sp, bold = true, color = AppColors.Green, maxLines = 1)
                    if (memorised) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.CheckCircle, contentDescription = "یاد ہے", tint = AppColors.Done)
                    }
                }
                LatinText(
                    listOf(dua.titleEn, Categories.titleUr(dua.category)).filter { it.isNotBlank() }.joinToString(" · "),
                    size = 11.sp,
                )
            }
            IconButton(onClick = { if (isPlaying) reciter.stop() else reciter.reciteDua(dua) }) {
                Icon(
                    if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "روکیں" else "سنیں",
                    tint = if (isPlaying) AppColors.Warn else AppColors.Green,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val preview = dua.lines.firstOrNull()?.arabic?.takeIf { it.isNotBlank() } ?: dua.arabic
        if (preview.isNotBlank()) {
            ArabicText(preview, Modifier.fillMaxWidth(), size = 22.sp, maxLines = 1, textAlign = TextAlign.Start)
        } else {
            UrduText(dua.urdu, Modifier.fillMaxWidth(), size = 15.sp, maxLines = 1, color = AppColors.Muted)
        }
    }
}
