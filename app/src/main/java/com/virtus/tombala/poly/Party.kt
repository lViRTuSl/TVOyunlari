package com.virtus.tombala.poly

import java.net.InetAddress
import kotlin.concurrent.thread

/** Oyuna bağlı bir ekran: televizyon ([board]) ya da oyuncu telefonu. */
class PartyLink(val ws: Ws?, val out: (String) -> Unit) { var board = false; var dev = ""; var seen = false }

/** Büyük ekranın yürüttüğü, telefonların yerel ağdan katıldığı oyun. */
interface PartyGame {
    var url: String?
    fun handle(l: PartyLink, m: Obj)
    fun drop(l: PartyLink)
    fun close()
}

/** Oyunun yerel ağdaki sayfası ve bağlantıları. Gizli numara çerezi MultiPoly ile ortaktır. */
open class PartyServer(private val game: PartyGame, private val asset: (String) -> ByteArray?, bind: InetAddress?, port: Int, private val address: () -> String?) {
    private val http = HttpServer(bind, port, ::page, ::socket)
    val port get() = http.port
    @Volatile private var stop = false
    init { thread(isDaemon = true, name = "oyun-ag") { while (!stop) { runCatching { refresh() }; Thread.sleep(3000) } } }
    /** Ağ sonradan bağlanmış ya da adres değişmiş olabilir. */
    fun refresh() { game.url = address()?.let { "http://$it:$port/" } }
    fun close() { stop = true; http.close(); game.close() }

    private fun page(r: Request): Response {
        val name = when (r.path) { "/", "/index.html" -> "index.html"; else -> r.path.removePrefix("/") }
        val b = (if (".." in name || name.endsWith(".bin")) null else asset(name)) ?: return Response(404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        val type = when (name.substringAfterLast('.')) { "html" -> "text/html; charset=utf-8"; "js" -> "text/javascript; charset=utf-8"; "css" -> "text/css; charset=utf-8"; "ttf" -> "font/ttf"; "mp3" -> "audio/mpeg"; else -> "application/octet-stream" }
        val h = arrayListOf("Cache-Control" to if (name.endsWith("ttf") || name.endsWith("mp3")) "max-age=86400" else "no-cache")
        if (name == "index.html") h += "Set-Cookie" to "mpdev=${r.cookie("mpdev")?.takeIf { it.length in 16..64 && it.all { c -> c.isLetterOrDigit() } } ?: Node.newDev()}; Path=/; Max-Age=63072000; SameSite=Lax"
        return Response(200, type, b, h)
    }

    private fun socket(ws: Ws, r: Request) {
        val l = PartyLink(ws) { ws.send(it) }
        try { ws.loop { t -> runCatching { val m = Json.obj(t); if (m.s("t") != "p") game.handle(l, m) }.onFailure { it.printStackTrace() } } } finally { game.drop(l) }
    }
}
