package com.virtus.tombala.okey

import android.content.Context
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PolyActivity
import java.io.File

/** Okey ekranı: ortak sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
class OkeyActivity : PolyActivity() {
    override val game = "okey"
    override val home get() = "http://127.0.0.1:${OkeyHost.server(this).port}/"
    override fun begin() { OkeyHost.server(this) }
    override fun front(on: Boolean) { if (on) OkeyHost.server(this).refresh() }
    override fun online(s: OnlineSpec) = OkeyHost.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) OkeyHost.stop() }
}

object OkeyHost {
    private var server: PartyServer? = null

    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        // Ortak biçim ve QR Çok Bilmiş'in, kart sesleri TVuno'nun, yazı tipleri MultiPoly'nin klasöründedir
        PartyServer(Table(File(app.filesDir, "okey")), { f -> read("okey/$f") ?: read("bilgi/$f") ?: read("poly/$f") ?: if (f.startsWith("ses/")) read("uno/$f") else null }, null, OKEY_PORT, "okey", File(app.filesDir, "okey/kod.txt")) { Node.lanAddress() }.also { server = it }
    }

    @Synchronized fun stop() { server?.close(); server = null }
}
