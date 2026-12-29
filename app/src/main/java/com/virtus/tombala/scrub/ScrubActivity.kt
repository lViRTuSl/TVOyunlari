package com.virtus.tombala.scrub

import android.content.Context
import com.virtus.tombala.BuildConfig
import com.virtus.tombala.Fetch
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.PolyActivity
import java.io.File
import kotlin.concurrent.thread

/** scrubTV ekranı: ortak sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
open class ScrubActivity : PolyActivity() {
    protected open val host: ScrubHost get() = ScrubHost.TR
    override val game: String? get() = if (host === ScrubHost.EN) "scrub-en" else "scrub"
    override val home get() = "http://127.0.0.1:${host.server(this).port}/"
    override fun begin() { host.server(this) }
    override fun front(on: Boolean) { if (on) host.server(this).refresh() }
    override fun online(s: OnlineSpec) = host.server(this).goOnline(s)
    override fun onDestroy() { super.onDestroy(); if (isFinishing) host.stop() }
}

/** İngilizce öğreten sürüm; sayfa aynıdır, dil sunucudan gelir. */
class ScrubEnglishActivity : ScrubActivity() { override val host get() = ScrubHost.EN }

class ScrubHost private constructor(private val lang: Lang, private val port: Int) {
    private var server: PartyServer? = null

    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext; val dir = File(app.filesDir, "scrub-${lang.code}").apply { mkdirs() }
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        val own = Own(File(dir, "bizim.txt")); val dict = Dict(lang, { read("scrub/${lang.code}.$it")!! }, own)
        // Ortak biçim ve QR Çok Bilmiş'in, yazı tipleri MultiPoly'nin, sesler öteki oyunların klasöründedir
        PartyServer(Table(dir, dict, own), { f -> read("scrub/$f") ?: read("bilgi/$f") ?: read("poly/$f") ?: if (f.startsWith("ses/")) read("uno/$f") ?: read("okey/$f") ?: read("tabu/$f") else null }, null, port, if (lang.tr) "scrub" else "scrub-en", File(dir, "kod.txt")) { Node.lanAddress() }.also { server = it; fresh(app, dir, dict, it) }
    }

    @Synchronized fun stop() { server?.close(); server = null }

    /** Depodaki ek kelime dosyası: önce son indirilen (yoksa uygulamadaki) okunur, sonra açılışta ve 6 saatte bir yenisine bakılır. */
    private fun fresh(app: Context, dir: File, dict: Dict, mine: PartyServer) {
        val file = File(dir, "ek.txt"); val tag = File(dir, "ek.etiket")
        fun use(t: String) { val (add, ban) = patch(lang, t); dict.extra = add; dict.banned = ban }
        runCatching { use(if (file.exists()) file.readText() else app.assets.open("scrub-${lang.code}.txt").use { it.readBytes().toString(Charsets.UTF_8) }) }
        thread(isDaemon = true, name = "scrub-kelime") {
            while (server === mine) {
                runCatching { Fetch.get(app, BuildConfig.WORDS_URL.replace("{dil}", lang.code), if (file.exists()) runCatching { tag.readText() }.getOrNull() else null)?.let { r -> if (r.text.startsWith("#")) { file.writeText(r.text); if (r.tag != null) tag.writeText(r.tag) else tag.delete(); use(r.text) } } }
                var n = 0; while (n++ < 360 && server === mine) Thread.sleep(60_000)
            }
        }
    }

    companion object { val TR = ScrubHost(Lang.TR, SCRUB_PORT); val EN = ScrubHost(Lang.EN, SCRUB_EN_PORT) }
}
