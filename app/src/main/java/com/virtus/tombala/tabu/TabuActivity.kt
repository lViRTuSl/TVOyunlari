package com.virtus.tombala.tabu

import android.content.Context
import com.virtus.tombala.BuildConfig
import com.virtus.tombala.Fetch
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.PolyActivity
import java.io.File

/** TabuTV ekranı: ortak sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
class TabuActivity : PolyActivity() {
    override val game = "tabu"
    override val home get() = "http://127.0.0.1:${TabuHost.server(this).port}/"
    override fun begin() { TabuHost.server(this) }
    override fun front(on: Boolean) { if (on) TabuHost.server(this).refresh() }
    override fun online(s: OnlineSpec) = TabuHost.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) TabuHost.stop() }
}

object TabuHost {
    private var server: PartyServer? = null

    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext; val dir = File(app.filesDir, "tabutv")
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        val cards = Cards(dir, { read("tabu.txt")!!.toString(Charsets.UTF_8) }) { tag -> Fetch.get(app, BuildConfig.CARDS_URL, tag)?.let { Cards.Fetched(it.text, it.tag) } }
        // Ortak biçim ve QR Çok Bilmiş'in, yazı tipleri MultiPoly'nin, seslerin bir bölümü TVuno'nun klasöründedir
        PartyServer(Table(dir, cards), { f -> read("tabu/$f") ?: read("bilgi/$f") ?: read("poly/$f") ?: read("uno/$f") }, null, TABU_PORT, "tabu", File(dir, "kod.txt")) { Node.lanAddress() }.also { server = it }
    }

    @Synchronized fun stop() { server?.close(); server = null }
}
