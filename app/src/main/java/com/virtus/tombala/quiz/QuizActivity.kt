package com.virtus.tombala.quiz

import android.content.Context
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PolyActivity
import java.io.File

/** Çok Bilmiş ekranı: MultiPoly'nin sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
class QuizActivity : PolyActivity() {
    override val game = "bilgi"
    override val home get() = "http://127.0.0.1:${QuizHost.server(this).port}/"
    override fun begin() { QuizHost.server(this) }
    override fun front(on: Boolean) { if (on) QuizHost.server(this).refresh() }
    override fun online(s: OnlineSpec) = QuizHost.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) QuizHost.stop() }
}

object QuizHost {
    private var server: QuizServer? = null

    @Synchronized fun server(c: Context): QuizServer = server ?: run {
        val app = c.applicationContext
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        val quiz = Quiz(File(app.filesDir, "bilgi"), { Bank.open(app.assets.open("bilgi/sorular.bin").use { it.readBytes() }) })
        // Yazı tipleri MultiPoly klasöründedir
        QuizServer(quiz, { f -> read("bilgi/$f") ?: if (f.endsWith(".ttf")) read("poly/$f") else null }, keep = File(app.filesDir, "bilgi/kod.txt")).also { server = it }
    }

    @Synchronized fun stop() { server?.close(); server = null }
}
