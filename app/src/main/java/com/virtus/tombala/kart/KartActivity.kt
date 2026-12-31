package com.virtus.tombala.kart

import android.content.Context
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.PolyActivity
import java.io.File

/** Batak ve Pis Yedili ekranları: ortak sayfa kabuğu, ortak masa sayfası (assets/iskambil), oyunun kendi sunucusu. */
abstract class KartActivity(private val host: KartHost) : PolyActivity() {
    override val game get() = host.kind.key
    override val home get() = "http://127.0.0.1:${host.server(this).port}/"
    override fun begin() { host.server(this) }
    override fun front(on: Boolean) { if (on) host.server(this).refresh() }
    override fun online(s: OnlineSpec) = host.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) host.stop() }
}
class BatakActivity : KartActivity(BatakHost)
class PisActivity : KartActivity(PisHost)

open class KartHost(val kind: Kind, private val port: Int) {
    private var server: PartyServer? = null
    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext; val key = kind.key
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        // Oyunun kendi dosyaları, iki oyunun ortak masası, sonra öteki oyunlardan ortak parçalar ve sesler
        PartyServer(Table(kind, File(app.filesDir, key)), { f -> read("$key/$f") ?: read("iskambil/$f") ?: read("bilgi/$f") ?: read("poly/$f") ?: read("uno/$f") }, null, port, key, File(app.filesDir, "$key/kod.txt")) { Node.lanAddress() }.also { server = it }
    }
    @Synchronized fun stop() { server?.close(); server = null }
}
object BatakHost : KartHost(BatakKind, BATAK_PORT)
object PisHost : KartHost(PisKind, PIS_PORT)
