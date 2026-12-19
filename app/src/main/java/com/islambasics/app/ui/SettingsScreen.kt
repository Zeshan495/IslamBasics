package com.islambasics.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islambasics.app.core.Lang
import com.islambasics.app.core.LocalReciter
import com.islambasics.app.core.VoiceGender
import com.islambasics.app.core.VoiceOption
import com.islambasics.app.core.ReleaseInfo
import com.islambasics.app.core.UpdateState
import com.islambasics.app.core.Updater
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val reciter = LocalReciter.current
    val scope = rememberCoroutineScope()
    val update by Updater.state.collectAsState()

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader("ترتیبات", "Settings", onBack) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------------- version + update
            AppCard(highlight = update is UpdateState.Available) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Green),
                        contentAlignment = Alignment.Center,
                    ) {
                        EightPointStar(Modifier.size(32.dp), AppColors.Gold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        UrduText("اسلام کی بنیادی باتیں", size = 18.sp, bold = true, color = AppColors.Green)
                        UrduText("موجودہ ورژن: ${Updater.currentVersion}", size = 15.sp)
                        LatinText("Version ${Updater.currentVersion}", size = 11.sp, ltr = true)
                    }
                }
                Spacer(Modifier.height(10.dp))
                UpdateSection(
                    state = update,
                    onCheck = { scope.launch { Updater.check() } },
                    onDownload = { r -> scope.launch { Updater.downloadAndInstall(context, r) } },
                    onInstall = { s -> Updater.install(context, s.uri) },
                    onOpenPage = { url -> Updater.openUrl(context, url) },
                )
            }

            // ---------------- voice
            SectionTitle("آواز", "Voice")
            AppCard {
                UrduText("پڑھنے کی رفتار", size = 16.sp, bold = true, color = AppColors.Green)
                SpeedControl()
                OutlinedButton(onClick = { reciter.openVoiceInstaller() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = AppColors.Green)
                    Spacer(Modifier.width(8.dp))
                    Text("عربی / اردو آواز انسٹال کریں", color = AppColors.Green)
                }
            }

            VoiceChoiceCard()

            // ---------------- text size
            SectionTitle("حروف کا سائز", "Text size")
            AppCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1f to "عام", 1.15f to "بڑا", 1.3f to "بہت بڑا").forEach { (scale, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(LearningProgress.textScale - scale) < 0.01f,
                            onClick = { LearningProgress.textScale = scale },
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

            // ---------------- about
            SectionTitle("ایپ کے بارے میں", "About")
            AppCard {
                UrduText(
                    "یہ ایپ مفت اور اوپن سورس ہے۔ مسائل فقہ حنفی کے مطابق ہیں۔ کسی غلطی کی صورت میں GitHub پر اطلاع دیں۔",
                    size = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { Updater.openUrl(context, Updater.repoUrl) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = AppColors.Green)
                        Spacer(Modifier.width(6.dp))
                        Text("GitHub", color = AppColors.Green)
                    }
                    Button(onClick = { Updater.shareApp(context) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("شیئر کریں")
                    }
                }
                LatinText(Updater.repo, Modifier.fillMaxWidth().padding(top = 6.dp), size = 11.sp, ltr = true, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UpdateSection(
    state: UpdateState,
    onCheck: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (UpdateState.ReadyToInstall) -> Unit,
    onOpenPage: (String) -> Unit,
) {
    when (state) {
        is UpdateState.Idle -> CheckButton(onCheck)
        is UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(22.dp), color = AppColors.Green, strokeWidth = 3.dp)
            Spacer(Modifier.width(10.dp))
            UrduText("نیا ورژن چیک ہو رہا ہے…", size = 15.sp)
        }
        is UpdateState.UpToDate -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AppColors.Done)
                Spacer(Modifier.width(8.dp))
                UrduText("آپ کے پاس تازہ ترین ورژن ہے", size = 15.sp, color = AppColors.Done)
            }
            CheckButton(onCheck)
        }
        is UpdateState.Available -> {
            UrduText("نیا ورژن دستیاب ہے: ${state.release.version}", size = 16.sp, bold = true, color = AppColors.GoldDark)
            val notes = state.release.notes.lines().filter { it.isNotBlank() }.take(6).joinToString("\n")
            if (notes.isNotBlank()) LatinText(notes, size = 12.sp, ltr = true)
            if (state.release.sizeBytes > 0) {
                LatinText("Size: %.1f MB".format(state.release.sizeBytes / 1_048_576f), size = 11.sp, ltr = true)
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { onDownload(state.release) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Green),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اپڈیٹ کریں")
            }
        }
        is UpdateState.Downloading -> {
            UrduText("ڈاؤن لوڈ ہو رہا ہے… ${(state.progress * 100).toInt()}%", size = 15.sp)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = AppColors.Gold,
                trackColor = AppColors.CreamDeep,
            )
        }
        is UpdateState.ReadyToInstall -> {
            UrduText("ڈاؤن لوڈ مکمل۔ انسٹال کی اجازت مانگی جائے تو اجازت دیں۔", size = 15.sp)
            Button(onClick = { onInstall(state) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("انسٹال کریں")
            }
        }
        is UpdateState.Failed -> {
            UrduText(state.messageUr, size = 15.sp, color = AppColors.Warn)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CheckButton(onCheck, Modifier.weight(1f))
                OutlinedButton(
                    onClick = { onOpenPage(state.release?.pageUrl ?: Updater.releasesUrl) },
                    modifier = Modifier.weight(1f),
                ) { Text("GitHub پر کھولیں", color = AppColors.Green) }
            }
        }
    }
}

@Composable
private fun CheckButton(onCheck: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedButton(onClick = onCheck, modifier = modifier) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = AppColors.Green)
        Spacer(Modifier.width(8.dp))
        Text("اپڈیٹ چیک کریں", color = AppColors.Green)
    }
}

/** Male / female voice (male by default) and the exact installed voice, with preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceChoiceCard() {
    val reciter = LocalReciter.current
    val gender by reciter.gender.collectAsState()
    val voices by reciter.voices.collectAsState()
    val chosen by reciter.chosenVoice.collectAsState()

    AppCard {
        UrduText("آواز کی قسم", size = 16.sp, bold = true, color = AppColors.Green)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(VoiceGender.MALE to "مرد کی آواز", VoiceGender.FEMALE to "عورت کی آواز").forEach { (g, label) ->
                FilterChip(
                    selected = gender == g,
                    onClick = { reciter.setGender(g) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.Green,
                        selectedLabelColor = Color.White,
                        containerColor = AppColors.CardWhite,
                    ),
                )
            }
        }
        if (reciter.usesPitchFallback(Lang.ARABIC) && gender == VoiceGender.MALE && chosen[Lang.ARABIC] == null) {
            UrduText(
                "اس فون میں مرد کی عربی آواز نہیں ملی، اس لیے آواز کو بھاری کر دیا گیا ہے۔ نیچے دی گئی آوازیں سن کر خود بھی چن سکتے ہیں، یا Google Text-to-speech میں مزید آوازیں انسٹال کریں۔",
                size = 13.sp,
                color = AppColors.Muted,
            )
        }
        VoiceList("عربی آوازیں", Lang.ARABIC, voices[Lang.ARABIC].orEmpty(), chosen[Lang.ARABIC])
        VoiceList("اردو آوازیں", Lang.URDU, voices[Lang.URDU].orEmpty(), chosen[Lang.URDU])
    }
}

@Composable
private fun VoiceList(titleUr: String, lang: Lang, list: List<VoiceOption>, chosen: String?) {
    val reciter = LocalReciter.current
    Spacer(Modifier.height(10.dp))
    UrduText(titleUr, size = 15.sp, bold = true, color = AppColors.Green)
    if (list.isEmpty()) {
        UrduText("اس فون میں یہ آواز انسٹال نہیں۔", size = 13.sp, color = AppColors.Muted)
        return
    }
    VoiceRow(
        label = "خودکار (اوپر چنی گئی قسم کے مطابق)",
        selected = chosen == null,
        onSelect = { reciter.setChosenVoice(lang, null) },
        onPreview = { reciter.preview(lang, null) },
    )
    list.forEachIndexed { i, v ->
        val tags = listOfNotNull(
            when (v.gender) {
                VoiceGender.MALE -> "مرد"
                VoiceGender.FEMALE -> "عورت"
                null -> null
            },
            if (v.needsInternet) "انٹرنیٹ" else null,
        )
        VoiceRow(
            label = "آواز ${i + 1}" + if (tags.isEmpty()) "" else " · " + tags.joinToString(" · "),
            selected = chosen == v.name,
            onSelect = { reciter.setChosenVoice(lang, v.name) },
            onPreview = { reciter.preview(lang, v.name) },
        )
    }
}

@Composable
private fun VoiceRow(label: String, selected: Boolean, onSelect: () -> Unit, onPreview: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Green),
        )
        UrduText(label, Modifier.weight(1f), size = 14.sp)
        IconButton(onClick = onPreview) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "سنیں", tint = AppColors.Green)
        }
    }
}
