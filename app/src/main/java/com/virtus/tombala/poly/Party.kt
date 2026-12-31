package com.virtus.tombala.poly

import java.io.File
import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Son oyuncu kalkamaz: masa robotlara kalmaz. */
const val ALONE = "Masada senden başka oyuncu yok. Oyunu bitirebilir ya da kaydedip çıkabilirsin."

/** Oyuna bağlı bir ekran: televizyon ([board]) ya da oyuncu telefonu. */
class PartyLink(val ws: Ws?, /** İnternet üzerinden bağlı: izler ve oynar ama masayı yönetemez. */ val guest: Boolean = false, /** Oyunu yürüten cihazın kendi ekranı. */ val local: Boolean = false, val out: (String) -> Unit) {
    var board = false; var dev = ""; var seen = false
    /** Kapıda: şifre ya da onay bekliyor, oyundan bir şey göremez. */
    var gate = false
}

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
    /** Masada bu gizli numaranın yeri var mı? */
    fun knows(dev: String): Boolean = false
    fun devOf(id: Int): String? = null
    /** Bu ekran evdeki yönetici oyuncunun mu? Kuran televizyonsa isteklere o da cevap verebilir. */
    fun leads(l: PartyLink): Boolean = false
    /** Listede görünen ad: masayı kuranın ya da evdeki ilk oyuncunun adı. */
    fun host(): String = ""
}

/** Oyunun sayfası ve bağlantıları: evdekiler yerel ağdan, ötekiler aktarma sunucusundan aynı masaya gelir. [kind] oyunun ağdaki adı, [keep] kodun saklandığı dosya. */
open class PartyServer(private val game: PartyGame, private val asset: (String) -> ByteArray?, bind: InetAddress?, port: Int, private val kind: String = "", keep: File? = null, private val address: () -> String?) {
    private val http = HttpServer(bind, port, ::page, ::socket)
    val port get() = http.port
    val code = Code(keep)
    @Volatile private var stop = false
    private val links = CopyOnWriteArrayList<PartyLink>()
    @Volatile private var relay: Relay? = null; private var chat = Chat()
    val online get() = relay != null
    private val gate = Any()
    private val door = Door { spread() }
    /** "Arkadaş çağır"a basıldı: tek başına oynanan oyun da listede görünür. [crowd]: bu oyunda en az iki kişi oldu. */
    @Volatile private var invited = false; private var crowd = false
    private val beacon: () -> Obj? = { val (n, s) = game.info(); mapOf("game" to kind, "port" to port, "code" to code.text, "name" to game.host(), "n" to n, "step" to s, "lock" to door.lock.isNotEmpty()) }

    init {
        thread(isDaemon = true, name = "oyun-ag") { while (!stop) { runCatching { refresh(); tellList(); if (door.waiting) synchronized(gate) { spread() } }; Thread.sleep(3000) } }
        if (kind.isNotEmpty()) Beacon.add(beacon)
    }
    /** Ağ sonradan bağlanmış ya da adres değişmiş olabilir. İnternet varken davet bağlantısı, yokken ev adresi gösterilir. */
    fun refresh() { game.url = relay?.link ?: address()?.let { "http://$it:$port/" } }
    fun close() { stop = true; Beacon.remove(beacon); relay?.close(); http.close(); game.close() }

    /** TabuTV aynı odada oynanır: koduyla uzaktan da girilir ama herkese açık listede görünmez. */
    private fun tellList() {
        val r = relay ?: return; val (n, s) = game.info(); if (n > 1) crowd = true else if (s == "LOBBY") crowd = false
        r.info(n, s, game.host(), door.lock.isNotEmpty(), kind == "tabu" || s != "LOBBY" && !crowd && !invited)
    }

    /** Masayı [s] sunucusuyla internete de açar; null ise yalnız ev ağında sürer. */
    @Synchronized fun goOnline(s: OnlineSpec?) {
        if (stop || s != null && relay != null) return
        relay?.close(); chat = Chat(); val far = java.util.concurrent.ConcurrentHashMap<Int, PartyLink>()
        relay = s?.let { Relay(it, code, { r -> far[r.id] = PartyLink(null, true, out = r::send).also { l -> links += l } }, { i, t -> far[i]?.let { l -> heard(l, t) } }, { i -> far.remove(i)?.let(::lost) }, { runCatching { refresh(); tellList() }; links.forEach(::tellOnline) }) }
        links.forEach(::tellOnline)
    }
    /** Oyunun kodu ve bağlantı durumu; şifrenin kendisi yalnız kuranın ekranına gider. */
    private fun tellOnline(l: PartyLink) {
        val r = relay; val m = linkedMapOf<String, Any?>("t" to "online", "code" to code.text, "on" to (l.guest || r?.on == true), "net" to (r != null), "lock" to if (judge(l)) door.lock else door.lock.isNotEmpty(), "boss" to judge(l))
        r?.link?.let { m["link"] = it }; if (!l.guest) m["err"] = r?.error; l.out(Json.write(m))
    }

    // Kapı

    /** İsteklere kuranın ekranı cevap verir; kuran televizyonsa evdeki yönetici telefon da. */
    private fun judge(l: PartyLink) = l.local || !l.guest && !l.gate && game.leads(l)
    private fun spread() { val t = door.list(); for (l in links) if (!l.gate) l.out(if (judge(l)) t else "{\"t\":\"knock\",\"l\":[]}"); links.forEach(::tellOnline) }
    private fun welcome(l: PartyLink) { tellOnline(l); if (l.gate) return; if (online) l.out(Json.write(mapOf("t" to "chat", "all" to true, "l" to chat.all))); if (door.waiting && judge(l)) l.out(door.list()) }
    private fun lost(l: PartyLink) { links -= l; synchronized(gate) { door.gone(l) }; game.drop(l) }

    private fun hello(l: PartyLink, m: Obj) {
        val dev = m.s("dev"); val board = m.b("board"); door.gone(l); l.dev = dev
        if (l.local || (if (board) door.known("tv:$dev") else game.knows(dev) || door.known(dev))) { l.gate = false; game.handle(l, m) }
        else {
            l.gate = true
            if (door.open(m.s("pin"), l.out)) if (board) door.knock(l, dev, "", -1, true, l.guest, l.out) { l.gate = false; game.handle(l, m); welcome(l) } else game.handle(l, m)
        }
        welcome(l)
    }
    /** Yeni gelen adını yazdı ya da kopan biri yerini istiyor. */
    private fun ask(l: PartyLink, m: Obj) {
        if (l.board) return; val name = if (m.s("t") == "claim") game.devOf(m.i("id"))?.let { d -> game.face(PartyLink(null) {}.also { it.dev = d })?.s("name") }.orEmpty() else m.s("name")
        if (name.isBlank()) return; door.knock(l, l.dev, name, Door.av(m), false, l.guest, l.out) { l.gate = false; game.handle(l, m); welcome(l) }
    }

    private fun heard(l: PartyLink, text: String) = runCatching {
        val m = Json.obj(text)
        when (val t = m.s("t")) {
            "p" -> Unit
            "chat" -> if (online && !l.gate) game.face(l)?.let { chat.add(it, m.s("x")) }?.let { x -> val c = Json.write(mapOf("t" to "chat", "l" to listOf(x))); links.forEach { if (!it.gate) it.out(c) } }
            "hello" -> synchronized(gate) { hello(l, if (l.local) m else m - "host") }
            "let" -> synchronized(gate) { if (judge(l)) door.answer(m.i("id"), m.b("ok")) }
            "lock" -> synchronized(gate) { if (judge(l) && !door.setLock(m.s("v"))) l.out(Json.write(mapOf("t" to "err", "x" to "Şifre 4 ile 8 rakam arasında olmalı"))) }
            "invite" -> if (judge(l)) { invited = true; tellList() }
            else -> if (l.gate) { if (t == "join" || t == "claim") synchronized(gate) { ask(l, m) } }
                else { val was = if (t == "kick") game.devOf(m.i("id")) else if (t == "quit" && !l.board) l.dev else null; game.handle(l, m); if (was != null && !game.knows(was)) synchronized(gate) { door.forget(was); links.forEach { if (it.dev == was && !it.board && !it.local) it.gate = true } }; if (t == "join" || t == "leave" || t == "kick" || t == "claim" || t == "quit" || t == "sit") { runCatching { tellList() }; tellOnline(l) } }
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
        val l = PartyLink(ws, local = r.from.isLoopbackAddress) { ws.send(it) }; links += l
        try { ws.loop { t -> heard(l, t) } } finally { lost(l) }
    }
}
