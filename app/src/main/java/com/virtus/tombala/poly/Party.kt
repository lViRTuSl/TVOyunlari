package com.virtus.tombala.poly

import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Oyuna bağlı bir ekran: televizyon ([board]) ya da oyuncu telefonu. */
class PartyLink(val ws: Ws?, /** Başka evden, internet üzerinden bağlı: izler ve oynar ama masayı yönetemez. */ val guest: Boolean = false, val out: (String) -> Unit) { var board = false; var dev = ""; var seen = false }

/** Büyük ekranın yürüttüğü, telefonların yerel ağdan katıldığı oyun. */
interface PartyGame {
    var url: String?
    fun handle(l: PartyLink, m: Obj)
    fun drop(l: PartyLink)
    fun close()
    /** Sohbette görünen oyuncu (id, name, color); masada yeri yoksa null. */
    fun face(l: PartyLink): Obj? = null
    /** Online listede görünen durum: bağlı kişi sayısı ve aşama. */
    fun info(): Pair<Int, String> = 0 to "LOBBY"
}

/** Oyunun yerel ağdaki sayfası ve bağlantıları. Gizli numara çerezi MultiPoly ile ortaktır. */
open class PartyServer(private val game: PartyGame, private val asset: (String) -> ByteArray?, bind: InetAddress?, port: Int, private val address: () -> String?) {
    private val http = HttpServer(bind, port, ::page, ::socket)
    val port get() = http.port
    @Volatile private var stop = false
    init { thread(isDaemon = true, name = "oyun-ag") { while (!stop) { runCatching { refresh(); relay?.let { r -> game.info().let { r.info(it.first, it.second) } } }; Thread.sleep(3000) } } }
    /** Ağ sonradan bağlanmış ya da adres değişmiş olabilir. */
    fun refresh() { game.url = address()?.let { "http://$it:$port/" } }
    fun close() { stop = true; relay?.close(); http.close(); game.close() }

    // Online oyun: aynı masa, uzaktakiler aktarma sunucusundan bağlanır

    private val links = CopyOnWriteArrayList<PartyLink>()
    @Volatile private var relay: Relay? = null; private var chat = Chat()
    val online get() = relay != null

    /** Masayı [s] adı ve parolasıyla online listeye koyar; null ise listeden kaldırır, masa evde sürer. */
    @Synchronized fun goOnline(s: OnlineSpec?) {
        if (stop || s != null && relay?.spec?.let { it.name == s.name && it.pin == s.pin } == true) return
        relay?.close(); chat = Chat(); val far = java.util.concurrent.ConcurrentHashMap<Int, PartyLink>()
        relay = s?.let { Relay(it, { r -> far[r.id] = PartyLink(null, true, r::send).also { l -> links += l } }, { i, t -> far[i]?.let { l -> heard(l, t) } }, { i -> far.remove(i)?.let { l -> links -= l; game.drop(l) } }, { links.forEach(::tellOnline) }) }
        links.forEach(::tellOnline)
    }
    private fun tellOnline(l: PartyLink) { val r = relay; l.out(Json.write(if (r == null) mapOf("t" to "online") else mapOf("t" to "online", "name" to r.spec.name, "on" to (l.guest || r.on)) + if (l.guest) emptyMap() else mapOf("pin" to r.spec.pin, "err" to r.error))) }

    private fun heard(l: PartyLink, text: String) = runCatching {
        val m = Json.obj(text)
        when (m.s("t")) {
            "p" -> Unit
            "chat" -> if (online) game.face(l)?.let { chat.add(it, m.s("x")) }?.let { x -> val t = Json.write(mapOf("t" to "chat", "l" to listOf(x))); links.forEach { it.out(t) } }
            else -> { game.handle(l, if (l.guest) m - "host" else m); if (m.s("t") == "hello" && online) { tellOnline(l); l.out(Json.write(mapOf("t" to "chat", "all" to true, "l" to chat.all))) } }
        }
    }.onFailure { it.printStackTrace() }

    private fun page(r: Request): Response {
        val name = when (r.path) { "/", "/index.html" -> "index.html"; else -> r.path.removePrefix("/") }
        val b = (if (".." in name || name.endsWith(".bin")) null else asset(name)) ?: return Response(404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        val type = when (name.substringAfterLast('.')) { "html" -> "text/html; charset=utf-8"; "js" -> "text/javascript; charset=utf-8"; "css" -> "text/css; charset=utf-8"; "ttf" -> "font/ttf"; "mp3" -> "audio/mpeg"; else -> "application/octet-stream" }
        val h = arrayListOf("Cache-Control" to if (name.endsWith("ttf") || name.endsWith("mp3")) "max-age=86400" else "no-cache")
        if (name == "index.html") h += "Set-Cookie" to "mpdev=${r.cookie("mpdev")?.takeIf { it.length in 16..64 && it.all { c -> c.isLetterOrDigit() } } ?: Node.newDev()}; Path=/; Max-Age=63072000; SameSite=Lax"
        return Response(200, type, b, h)
    }

    private fun socket(ws: Ws, r: Request) {
        val l = PartyLink(ws) { ws.send(it) }; links += l
        try { ws.loop { t -> heard(l, t) } } finally { links -= l; game.drop(l) }
    }
}
