package com.virtus.tombala

import android.content.Context
import android.media.AudioAttributes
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
    JINGLE(R.raw.zil, 0.6f), XMAS(R.raw.yilbasi, 1f), BIRTHDAY(R.raw.dogumgunu, 1f),
}

/** Ses efektleri ve televizyonun kendi konuşma motoruyla Türkçe sayı okuma. */
class SoundBox(context: Context) {
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
    private val ids = Fx.entries.associateWith { pool.load(context, it.res, 1) }
    private var playing = 0
    private var tts: TextToSpeech? = null
    /** null: henüz bilinmiyor. false: cihazda Türkçe ses yok. */
    var onVoiceKnown: (Boolean) -> Unit = {}
    private var voiceOk = false

    var effects = true
    var voice = true

    init {
        tts = runCatching {
            TextToSpeech(context) { status ->
                val t = tts
                voiceOk = status == TextToSpeech.SUCCESS && t != null &&
                    runCatching { t.setLanguage(Locale("tr", "TR")) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false)
                if (voiceOk) { t?.setAudioAttributes(attrs); t?.setSpeechRate(0.95f) }
                onVoiceKnown(voiceOk)
            }
        }.getOrNull()
    }

    fun play(fx: Fx, rate: Float = 1f) {
        if (effects) playing = pool.play(ids.getValue(fx), fx.volume, fx.volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun say(text: String) {
        if (voice && voiceOk) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "t")
    }

    fun number(n: Int) = say(numberWords(n))

    fun award(goal: Goal, mode: Mode, cheer: String, names: String) = say(
        "$cheer " + when (goal) {
            Goal.CINKO1 -> "Birinci çinko! $names"
            Goal.CINKO2 -> "İkinci çinko! $names"
            Goal.FULL -> (if (mode == Mode.BINGO) "Bingo! " else "Tombala! ") + names
        },
    )

    fun congratulate(names: String) = say("Tebrikler $names!")

    fun hush() { tts?.stop(); pool.autoPause() }
    fun release() { tts?.shutdown(); pool.release() }
}
