package com.virtus.tombala

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.virtus.tombala.engine.Goal
import com.virtus.tombala.engine.Mode
import java.util.Locale

private val BIR = listOf("", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz")
private val ON = listOf("", "on", "yirmi", "otuz", "kırk", "elli", "altmış", "yetmiş", "seksen", "doksan")
fun numberWords(n: Int) = "${ON[n / 10]} ${BIR[n % 10]}".trim()

enum class Fx(val res: Int, val volume: Float) {
    SPIN(R.raw.karisma, 0.55f), OUT(R.raw.cikis, 0.7f), LAND(R.raw.konma, 0.6f), HEAT(R.raw.alev, 0.6f),
    CINKO(R.raw.cinko, 0.9f), TOMBALA(R.raw.tombala, 1f), START(R.raw.basla, 0.7f),
    JINGLE(R.raw.zil, 0.6f), GAG(R.raw.komik, 0.8f), XMAS(R.raw.yilbasi, 1f), BIRTHDAY(R.raw.dogumgunu, 1f),
}

fun stageText(goal: Goal, place: Int, mode: Mode) = when (goal) {
    Goal.CINKO1 -> "Birinci çinko!"
    Goal.CINKO2 -> "İkinci çinko!"
    Goal.FULL -> listOf("", "İkinci ", "Üçüncü ")[(place - 1).coerceIn(0, 2)] + if (mode == Mode.BINGO) "bingo!" else "tombala!"
}.replaceFirstChar { it.titlecase(Locale("tr", "TR")) }

/** Ses efektleri ve uygulamaya gömülü Türkçe seslendirme. */
class SoundBox(context: Context) {
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
    private val ids = Fx.entries.associateWith { pool.load(context, it.res, 1) }
    private var playing = 0
    private var tts: TextToSpeech? = null
    private var voiceOk = false

    var effects = true
    var voice = true
        set(v) { field = v; if (!v) quiet() }
    /** Noel Baba konuşur. */
    var santa = false
    private val assets = context.assets
    private val speech = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private var player: MediaPlayer? = null

    init {
        tts = runCatching {
            TextToSpeech(context) { status ->
                val t = tts
                voiceOk = status == TextToSpeech.SUCCESS && t != null &&
                    runCatching { t.setLanguage(Locale("tr", "TR")) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false)
                if (voiceOk) { t?.setAudioAttributes(attrs); t?.setSpeechRate(0.95f) }
            }
        }.getOrNull()
    }

    fun play(fx: Fx, rate: Float = 1f) {
        if (effects) playing = pool.play(ids.getValue(fx), fx.volume, fx.volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    /** Hazır ses kayıtlarını art arda çalar; kayıt açılamazsa cümleyi televizyonun kendi sesi okur. */
    fun say(clips: List<String>, text: String) {
        if (!voice) return
        quiet(); next(clips, text)
    }

    /** Konuşan kaydın bitmesine kalan süre (ms). */
    fun left(): Long = player?.let { p -> runCatching { if (p.isPlaying) (p.duration - p.currentPosition).toLong() else 0L }.getOrDefault(0L) } ?: 0L

    private fun quiet() { player?.let { runCatching { it.release() } }; player = null; tts?.stop() }

    private fun next(clips: List<String>, text: String) {
        val clip = clips.firstOrNull() ?: return
        val p = MediaPlayer()
        player = p
        val ok = runCatching {
            p.setAudioAttributes(speech)
            assets.openFd("ses/${if (santa) "noel" else "normal"}/$clip.ogg").use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setOnPreparedListener { it.start() }
            p.setOnCompletionListener { if (player === p) { p.release(); player = null; next(clips.drop(1), text) } }
            p.setOnErrorListener { _, _, _ -> if (player === p) { quiet(); speak(text) }; true }
            p.prepareAsync()
        }.isSuccess
        if (!ok) { quiet(); speak(text) }
    }

    private fun speak(text: String) { if (voiceOk) tts?.speak(text.trim(), TextToSpeech.QUEUE_FLUSH, Bundle(), "t") }

    fun number(n: Int) = say(listOf("s$n"), numberWords(n))

    fun hush() { quiet(); pool.autoPause() }
    fun release() { quiet(); tts?.shutdown(); pool.release() }
}
