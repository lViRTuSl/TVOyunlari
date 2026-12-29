package com.virtus.tombala.uno

import android.content.Context
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PolyActivity
import java.io.File

/** TVuno ekranı: ortak sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
class UnoActivity : PolyActivity() {
    override val game = "uno"
    override val home get() = "http://127.0.0.1:${UnoHost.server(this).port}/"
    override fun begin() { UnoHost.server(this) }
    override fun front(on: Boolean) { if (on) UnoHost.server(this).refresh() }
    override fun online(s: OnlineSpec) = UnoHost.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) UnoHost.stop() }
}

object UnoHost {
    private var server: PartyServer? = null

    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        // Ortak biçim ve QR Çok Bilmiş'in, yazı tipleri MultiPoly'nin klasöründedir
        PartyServer(Table(File(app.filesDir, "tvuno")), { f -> read("uno/$f") ?: read("bilgi/$f") ?: read("poly/$f") }, null, UNO_PORT, "uno", File(app.filesDir, "tvuno/kod.txt")) { Node.lanAddress() }.also { server = it }
    }

    @Synchronized fun stop() { server?.close(); server = null }
}
