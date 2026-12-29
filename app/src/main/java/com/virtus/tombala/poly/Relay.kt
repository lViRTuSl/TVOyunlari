package com.virtus.tombala.poly

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread

/** Oyunun internetteki sunucusu. [game]: sunucudaki oyun adı (uno, okey…); [query]: katılanın sayfasına eklenir. */
class OnlineSpec(val base: String, val game: String, val version: String, val query: String = "", val tls: SSLSocketFactory? = null)

/** Aktarma sunucusundan gelen hata; [text] kullanıcıya gösterilir. */
class OnlineError(val text: String, val wait: Int = 0) : IOException(text)

/** Sunucuya kısa istek: [body] varsa POST. Hata olursa sunucunun kendi sözüyle [OnlineError] atar. */
fun onlineCall(base: String, path: String, body: Obj? = null, tls: SSLSocketFactory? = null): Obj {
    val c = URL(base + path).openConnection() as HttpURLConnection
    if (tls != null && c is HttpsURLConnection) c.sslSocketFactory = tls
    c.connectTimeout = 8000; c.readTimeout = 10_000; c.useCaches = false; c.setRequestProperty("User-Agent", "TVOyunlari")
    try {
        if (body != null) { c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(Json.write(body).toByteArray()) } }
        val code = try { c.responseCode } catch (e: IOException) { throw OnlineError("Online sunucuya ulaşılamadı, internet bağlantısına bak") }
        val t = (if (code < 400) c.inputStream else c.errorStream)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
        val m = runCatching { Json.obj(t) }.getOrNull() ?: throw OnlineError("Online sunucu şu an cevap vermiyor, biraz sonra yeniden dene")
        if (code >= 400) throw OnlineError(m.s("err").ifEmpty { "Online sunucu şu an cevap vermiyor" }, m.i("wait"))
        return m
    } finally { c.disconnect() }
}

/** Uzaktaki bir ekran. */
class Remote(val id: Int, private val relay: Relay) {
    /** Sayfanın nabzını sunucu cevaplar, kuranın nabız satırı internete çıkmaz. */
    fun send(text: String) { if (text != BEAT) relay.put("$id\n$text") }
    fun close() = relay.put("!\n{\"t\":\"bye\",\"i\":$id}")
    companion object { const val BEAT = "{\"t\":\"p\"}" }
}

/**
 * Oyunu yürüten cihazın aktarma sunucusuna bağlantısı. Uzaktan katılan her ekran için [open], mesajı için [text], ayrılınca [drop] çağrılır.
 * Bağlantı koparsa kendiliğinden yeniden kurulur; [close] oyunu listeden kaldırır.
 */
class Relay(val spec: OnlineSpec, private val code: Code, private val open: (Remote) -> Unit, private val text: (Int, String) -> Unit, private val drop: (Int) -> Unit, private val changed: () -> Unit) {
    @Volatile var id = ""; private set
    @Volatile var on = false; private set
    @Volatile private var seen = 0L
    /** Davet bağlantısı: her yerden açılır. Kısa kopmada değişmez, internet yoksa null. */
    val link: String? get() = if (on || id.isNotEmpty() && System.nanoTime() / 1_000_000 - seen < 25_000) "${spec.base}/k/${code.text}" else null
    /** Bağlanamıyorsa nedeni. */
    @Volatile var error: String? = null; private set
    private var key = ""
    @Volatile private var ws: Ws? = null
    @Volatile private var stop = false
    private val here = HashSet<Int>()
    private var info = ""; private var infoAt = 0L

    init { thread(isDaemon = true, name = "online") { var n = 0; while (!stop) { try { once(); n = 0 } catch (e: Exception) { if (!stop) fail(e) }; for (i in 0 until minOf(1 + n++, 8) * 5) if (!stop) Thread.sleep(200) } } }

    private fun fail(e: Exception) { val x = (e as? OnlineError)?.text ?: "İnternete bağlanılıyor"; if (e.message == "ws 404" || e.message == "ws 403") id = ""; if (x != error || on) { on = false; error = x; changed() } }

    private fun once() {
        if (id.isEmpty()) { val m = onlineCall(spec.base, "/api/kur", mapOf("yeni" to 1, "kod" to code.text, "sahip" to code.owner, "game" to spec.game, "name" to "", "ver" to spec.version, "q" to spec.query, "hide" to true), spec.tls); code.set(m.s("kod")); key = m.s("key"); id = m.s("id") }
        if (stop) return end()
        val w = Ws.connect(spec.base, timeout = 8000, path = "/kuran?id=$id&key=$key", tls = spec.tls); ws = w
        if (stop) return end()
        val beat = thread(isDaemon = true, name = "online-nabiz") { runCatching { while (!w.closed) { Thread.sleep(6000); w.send(Remote.BEAT); if (System.nanoTime() / 1_000_000 - w.lastHeard > 20_000) w.close() } } }
        info = ""; seen = System.nanoTime() / 1_000_000; on = true; error = null; changed()
        try {
            w.loop { t ->
                if (t == Remote.BEAT) return@loop
                if (t == "{\"t\":\"closed\"}") { id = ""; return@loop w.close() }
                when (t[0]) {
                    '+' -> { val i = t.substring(1).toInt(); here += i; open(Remote(i, this)) }
                    '-' -> { val i = t.substring(1).toInt(); if (here.remove(i)) drop(i) }
                    else -> { val i = t.substringBefore('\n').toInt(); if (i in here) text(i, t.substring(t.indexOf('\n') + 1)) }
                }
            }
        } finally { beat.interrupt(); for (i in here.toList()) { here -= i; drop(i) } }
        seen = System.nanoTime() / 1_000_000; if (!stop) { on = false; error = "İnternet bağlantısı koptu, yeniden bağlanılıyor"; changed() }
    }

    fun put(t: String) { ws?.send(t) }

    /** Listede görünen durum: oynayan kişi sayısı, oyunun aşaması, kuranın adı, şifreli mi; [hide] ise listede hiç görünmez. */
    fun info(n: Int, step: String, name: String, lock: Boolean, hide: Boolean) {
        val t = "$n/$step/$name/$lock/$hide"; val now = System.nanoTime() / 1_000_000; if (!on || t == info && now - infoAt < 600_000) return
        info = t; infoAt = now; put("!\n" + Json.write(mapOf("t" to "info", "n" to n, "step" to step, "name" to name.ifEmpty { "Televizyon" }, "lock" to lock, "hide" to hide)))
    }

    private fun end() { val w = ws; if (w == null || w.closed) { if (id.isNotEmpty()) runCatching { Ws.connect(spec.base, timeout = 5000, path = "/kuran?id=$id&key=$key", tls = spec.tls).let { it.send("!\n{\"t\":\"close\"}"); it.finish() } } } else { w.send("!\n{\"t\":\"close\"}"); w.finish() } }
    fun close() { if (stop) return; stop = true; on = false; thread(isDaemon = true, name = "online-kapat") { end() } }
}

/** Online oyunun sohbeti: son mesajlar oyunu yürüten cihazda durur, kaydedilmez. */
class Chat {
    private val list = ArrayList<Obj>(); private var n = 0; private val at = HashMap<Any, Long>()
    val all: List<Obj> get() = list.toList()
    /** Mesajı ekler; boşsa ya da aynı kişi çok hızlı yazıyorsa null. */
    fun add(who: Obj, text: String): Obj? {
        val x = text.filter { it >= ' ' }.trim().replace(Regex("\\s+"), " ").take(120); val t = System.nanoTime() / 1_000_000; val k = who["id"] ?: ""
        if (x.isEmpty() || t - (at[k] ?: -9999) < 600) return null
        at[k] = t; val m = who + mapOf("n" to ++n, "x" to x); list += m; if (list.size > 60) list.removeAt(0); return m
    }
}
