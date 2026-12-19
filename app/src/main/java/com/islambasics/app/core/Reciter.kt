package com.islambasics.app.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class Lang { ARABIC, URDU }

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
    ) {
        stop()
        val engine = tts ?: return
        if (lines.isEmpty()) return
        engine.setLanguage(if (lang == Lang.ARABIC) arabicLocale else urduLocale)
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

/** Provided by MainActivity; use `LocalReciter.current` in composables. */
val LocalReciter = staticCompositionLocalOf<Reciter> { error("Reciter not provided") }
