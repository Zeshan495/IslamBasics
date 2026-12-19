package com.islambasics.app.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class Lang { ARABIC, URDU }

enum class VoiceGender { MALE, FEMALE }

/** A text-to-speech voice installed on the phone. [gender] is null when the phone doesn't say. */
data class VoiceOption(
    val name: String,
    val lang: Lang,
    val gender: VoiceGender?,
    val needsInternet: Boolean,
)

/** What is currently being recited, so the UI can highlight it. */
data class Playing(
    /** Caller-chosen key, e.g. a dua id. */
    val key: String,
    /** Index of the line being spoken (-1 = whole text / recording). */
    val lineIndex: Int,
    /** 1-based repetition counter for memorisation mode. */
    val repetition: Int,
)

/**
 * Voice engine. Uses an optional real recording at assets/audio/<key>.mp3 if present,
 * otherwise the phone's Text-to-Speech (Arabic + Urdu voices).
 *
 * All public methods must be called on the main thread.
 */
class Reciter(private val context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _arabicAvailable = MutableStateFlow(true)
    /** False when the phone has no Arabic TTS voice installed. */
    val arabicAvailable: StateFlow<Boolean> = _arabicAvailable.asStateFlow()

    private val _urduAvailable = MutableStateFlow(true)
    val urduAvailable: StateFlow<Boolean> = _urduAvailable.asStateFlow()

    private val _playing = MutableStateFlow<Playing?>(null)
    val playing: StateFlow<Playing?> = _playing.asStateFlow()

    /** 0.5 (slow, for learning) .. 1.2 (normal). */
    private val _rate = MutableStateFlow(0.8f)
    val rate: StateFlow<Float> = _rate.asStateFlow()

    // ---------------- voice choice (male by default) ----------------
    private val prefs = context.applicationContext.getSharedPreferences("voice", Context.MODE_PRIVATE)

    private val _gender = MutableStateFlow(
        if (prefs.getString("gender", "male") == "female") VoiceGender.FEMALE else VoiceGender.MALE
    )
    val gender: StateFlow<VoiceGender> = _gender.asStateFlow()

    private val _voices = MutableStateFlow<Map<Lang, List<VoiceOption>>>(emptyMap())
    /** Installed voices per language, for the Settings screen. */
    val voices: StateFlow<Map<Lang, List<VoiceOption>>> = _voices.asStateFlow()

    private val _chosen = MutableStateFlow<Map<Lang, String?>>(
        mapOf(Lang.ARABIC to prefs.getString("voice_ARABIC", null), Lang.URDU to prefs.getString("voice_URDU", null))
    )
    /** Voice picked by hand in Settings (null = automatic by gender). */
    val chosenVoice: StateFlow<Map<Lang, String?>> = _chosen.asStateFlow()

    private var voiceObjects: Map<String, Voice> = emptyMap()

    private val arabicLocale = Locale("ar")
    private val urduLocales = listOf(Locale("ur", "PK"), Locale("ur"))
    private var urduLocale: Locale = Locale("ur", "PK")

    /** utteranceId -> Playing; last id of a run -> clears state. */
    private val pending = HashMap<String, Playing>()
    private var finalUtterance: String? = null
    private var runCounter = 0

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            main.post { onInit(status) }
        }
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            _arabicAvailable.value = false
            _urduAvailable.value = false
            return
        }
        _arabicAvailable.value = engine.isLanguageAvailable(arabicLocale) >= TextToSpeech.LANG_AVAILABLE
        val ur = urduLocales.firstOrNull { engine.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
        _urduAvailable.value = ur != null
        if (ur != null) urduLocale = ur
        engine.setSpeechRate(_rate.value)
        loadVoices(engine)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { pending[utteranceId]?.let { _playing.value = it } }
            }

            override fun onDone(utteranceId: String?) {
                main.post { if (utteranceId != null && utteranceId == finalUtterance) _playing.value = null }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { if (utteranceId == finalUtterance) _playing.value = null }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                main.post { if (utteranceId == finalUtterance) _playing.value = null }
            }
        })
        _ready.value = true
    }

    private fun loadVoices(engine: TextToSpeech) {
        val all: Set<Voice> = try {
            engine.voices ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
        voiceObjects = all.associateBy { it.name }
        fun options(lang: Lang, code: String): List<VoiceOption> = all
            .filter { v ->
                v.locale.language == code &&
                    !v.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
            .sortedWith(compareBy<Voice>({ it.isNetworkConnectionRequired }, { it.name }))
            .map { VoiceOption(it.name, lang, guessGender(it), it.isNetworkConnectionRequired) }
        _voices.value = mapOf(Lang.ARABIC to options(Lang.ARABIC, "ar"), Lang.URDU to options(Lang.URDU, "ur"))
    }

    /**
     * Android has no standard "gender" field. Many engines put male/female in the
     * voice name (e.g. Samsung); for Google voices we use known voice codes (best guess).
     */
    private fun guessGender(v: Voice): VoiceGender? {
        val text = (v.name + " " + v.features.orEmpty().joinToString(" ")).lowercase(Locale.ROOT)
        if ("female" in text) return VoiceGender.FEMALE
        if ("male" in text) return VoiceGender.MALE
        val code = Regex("-x-([a-z]{3})").find(text)?.groupValues?.getOrNull(1) ?: return null
        return when {
            code in GOOGLE_MALE -> VoiceGender.MALE
            code in GOOGLE_FEMALE -> VoiceGender.FEMALE
            else -> null
        }
    }

    private fun pickVoice(lang: Lang, override: String?): VoiceOption? {
        val list = _voices.value[lang].orEmpty()
        val wanted = override ?: _chosen.value[lang]
        if (wanted != null) list.firstOrNull { it.name == wanted }?.let { return it }
        return list.firstOrNull { it.gender == _gender.value && !it.needsInternet }
            ?: list.firstOrNull { it.gender == _gender.value }
    }

    /** Sets language, voice and pitch on the engine before speaking. */
    private fun applyVoice(engine: TextToSpeech, lang: Lang, override: String?) {
        engine.setLanguage(if (lang == Lang.ARABIC) arabicLocale else urduLocale)
        val option = pickVoice(lang, override)
        option?.let { voiceObjects[it.name] }?.let { engine.setVoice(it) }
        val handPicked = override != null || _chosen.value[lang] != null
        val pitch = when {
            handPicked -> 1f
            _gender.value == VoiceGender.MALE && option?.gender != VoiceGender.MALE -> MALE_FALLBACK_PITCH
            _gender.value == VoiceGender.FEMALE && option?.gender == VoiceGender.MALE -> 1.2f
            else -> 1f
        }
        engine.setPitch(pitch)
    }

    fun setGender(value: VoiceGender) {
        _gender.value = value
        prefs.edit().putString("gender", if (value == VoiceGender.FEMALE) "female" else "male").apply()
        // a new gender means automatic choice again
        setChosenVoice(Lang.ARABIC, null)
        setChosenVoice(Lang.URDU, null)
    }

    fun setChosenVoice(lang: Lang, name: String?) {
        _chosen.value = _chosen.value + (lang to name)
        prefs.edit().putString("voice_${lang.name}", name).apply()
    }

    /** True when no male voice was found, so a deeper pitch is used instead. */
    fun usesPitchFallback(lang: Lang): Boolean =
        _chosen.value[lang] == null && _gender.value == VoiceGender.MALE && pickVoice(lang, null)?.gender != VoiceGender.MALE

    /** Plays a short sample with a given voice (null = automatic). */
    fun preview(lang: Lang, voiceName: String?) {
        val sample = if (lang == Lang.ARABIC) "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ" else "السلام علیکم۔ یہ آواز کا نمونہ ہے۔"
        speakLines("preview", listOf(sample), lang, repeatEach = 1, pauseMs = 0, wholeText = true, voiceName = voiceName)
    }

    fun setRate(value: Float) {
        _rate.value = value.coerceIn(0.4f, 1.5f)
        tts?.setSpeechRate(_rate.value)
    }

    /** True if a human recording exists at assets/audio/<key>.mp3. */
    fun hasRecording(key: String): Boolean = try {
        context.assets.openFd("audio/$key.mp3").close(); true
    } catch (e: Exception) {
        false
    }

    /** Speak one text once. */
    fun speak(key: String, text: String, lang: Lang = Lang.ARABIC) {
        speakLines(key, listOf(text), lang, repeatEach = 1, pauseMs = 0, wholeText = true)
    }

    /**
     * Recite a dua: plays the recording if bundled, else TTS of the full Arabic text.
     */
    fun reciteDua(dua: Dua) {
        if (hasRecording(dua.id)) playRecording(dua.id) else if (dua.hasArabic) speak(dua.id, dua.arabic, Lang.ARABIC)
        else speak(dua.id, dua.urdu, Lang.URDU)
    }

    /**
     * Memorisation mode: speak each line [repeatEach] times with a pause,
     * then move to the next line. [playing] reports lineIndex/repetition.
     */
    fun speakLines(
        key: String,
        lines: List<String>,
        lang: Lang = Lang.ARABIC,
        repeatEach: Int = 3,
        pauseMs: Long = 1200,
        wholeText: Boolean = false,
        voiceName: String? = null,
    ) {
        stop()
        val engine = tts ?: return
        if (lines.isEmpty()) return
        applyVoice(engine, lang, voiceName)
        engine.setSpeechRate(_rate.value)
        val run = ++runCounter
        var lastId: String? = null
        lines.forEachIndexed { i, text ->
            for (r in 1..repeatEach.coerceAtLeast(1)) {
                val id = "r$run-$key-$i-$r"
                pending[id] = Playing(key, if (wholeText) -1 else i, r)
                engine.speak(text, TextToSpeech.QUEUE_ADD, null, id)
                lastId = id
                if (pauseMs > 0) {
                    val pid = "r$run-$key-$i-$r-pause"
                    pending[pid] = Playing(key, if (wholeText) -1 else i, r)
                    engine.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, pid)
                    lastId = pid
                }
            }
        }
        finalUtterance = lastId
        _playing.value = Playing(key, if (wholeText) -1 else 0, 1)
    }

    fun playRecording(key: String) {
        stop()
        try {
            val afd = context.assets.openFd("audio/$key.mp3")
            player = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { _playing.value = null; release(); player = null }
                prepare()
                start()
            }
            _playing.value = Playing(key, -1, 1)
        } catch (e: Exception) {
            _playing.value = null
        }
    }

    fun stop() {
        tts?.stop()
        player?.let { runCatching { it.stop(); it.release() } }
        player = null
        pending.clear()
        finalUtterance = null
        _playing.value = null
    }

    /** Opens the system screen to download TTS voice data (e.g. Arabic / Urdu). */
    fun openVoiceInstaller() {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            runCatching {
                context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
    }
}

private const val MALE_FALLBACK_PITCH = 0.78f

// Google Speech Services voice codes (best guess from Google's published voice list).
private val GOOGLE_MALE = setOf("ard", "are", "iol", "iom", "tpd")
private val GOOGLE_FEMALE = setOf("arc", "arz", "sfg", "iob", "iog", "tpc", "tpf")

/** Provided by MainActivity; use `LocalReciter.current` in composables. */
val LocalReciter = staticCompositionLocalOf<Reciter> { error("Reciter not provided") }
