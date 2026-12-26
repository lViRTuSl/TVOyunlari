package com.virtus.tombala.tabu

import android.content.Context
import android.os.Build
import android.util.Log
import com.virtus.tombala.BuildConfig
import com.virtus.tombala.Roots
import com.virtus.tombala.poly.Node
import com.virtus.tombala.poly.PartyServer
import com.virtus.tombala.poly.PolyActivity
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** TabuTV ekranı: ortak sayfa kabuğunu kendi sunucusuyla kullanır. Oyun ekran açıkken yürür, kapanınca kaldığı yerde saklanır. */
class TabuActivity : PolyActivity() {
    override val home get() = "http://127.0.0.1:${TabuHost.server(this).port}/"
    override fun begin() { TabuHost.server(this) }
    override fun front(on: Boolean) { if (on) TabuHost.server(this).refresh() }
    override fun onDestroy() { super.onDestroy(); if (isFinishing) TabuHost.stop() }
}

object TabuHost {
    private var server: PartyServer? = null

    @Synchronized fun server(c: Context): PartyServer = server ?: run {
        val app = c.applicationContext; val dir = File(app.filesDir, "tabutv")
        fun read(f: String) = runCatching { app.assets.open(f).use { it.readBytes() } }.getOrNull()
        val cards = Cards(dir, { read("tabu.txt")!!.toString(Charsets.UTF_8) }) { download(app, it) }
        // Ortak biçim ve QR Çok Bilmiş'in, yazı tipleri MultiPoly'nin, seslerin bir bölümü TVuno'nun klasöründedir
        PartyServer(Table(dir, cards), { f -> read("tabu/$f") ?: read("bilgi/$f") ?: read("poly/$f") ?: read("uno/$f") }, null, TABU_PORT) { Node.lanAddress() }.also { server = it }
    }

    @Synchronized fun stop() { server?.close(); server = null }

    /** Kart dosyasını depodan alır. [tag] son indirilenin etiketi: dosya değişmediyse GitHub 304 döner, bir şey inmez. */
    private fun download(app: Context, tag: String?): Cards.Fetched? {
        // İlk adres yanıt vermezse (engel, depo adı değişikliği) ikincisi depoyu numarasıyla bulur
        for ((i, u) in BuildConfig.CARDS_URL.split(' ').withIndex()) {
            val r = runCatching { ask(app, u, tag?.takeIf { it.startsWith("$i ") }?.substring(2)) }
            Log.i("TabuTV", "kart dosyası $i: ${r.getOrNull()?.first ?: r.exceptionOrNull()}")
            val (code, text, etag) = r.getOrNull() ?: continue
            if (code == 304) return null
            if (code == 200 && text != null) return Cards.Fetched(text, etag?.let { "$i $it" })
        }
        return null
    }

    private fun ask(app: Context, url: String, tag: String?): Triple<Int, String?, String?> {
        val c = URL(url).openConnection() as HttpURLConnection
        if (Build.VERSION.SDK_INT < 25 && c is javax.net.ssl.HttpsURLConnection) runCatching { Roots.factory(app) }.onSuccess { c.sslSocketFactory = it }
        c.connectTimeout = 10_000; c.readTimeout = 20_000; c.useCaches = false
        c.setRequestProperty("User-Agent", "TVOyunlari"); c.setRequestProperty("Accept", "application/vnd.github.raw, */*"); if (tag != null) c.setRequestProperty("If-None-Match", tag)
        try {
            if (c.responseCode != 200) return Triple(c.responseCode, null, null)
            val o = java.io.ByteArrayOutputStream(); val k = ByteArray(16_384)
            c.inputStream.use { i -> while (true) { val n = i.read(k); if (n < 0) break; o.write(k, 0, n); if (o.size() > 3_000_000) return Triple(413, null, null) } }
            return Triple(200, o.toByteArray().toString(Charsets.UTF_8), c.getHeaderField("ETag"))
        } finally { c.disconnect() }
    }
}
