package com.virtus.tombala.poly

import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap
import kotlin.concurrent.thread
import kotlin.random.Random

const val PORT = 8770
const val FIND_PORT = 8771

/** Ağda görülen bir oturum. */
class Found(val url: String, val node: String, val board: Boolean, val info: Obj, val at: Long)

/**
 * Bir cihazdaki MultiPoly: sunucu, saklanan oturumlar, ağdaki diğer cihazlar ve yedek kopyalar.
 * Oyunu bir cihaz yürütür; uygulamalı telefonlar her değişikliğin kopyasını tutar ve yürüten cihaz kaybolursa sırayla devralır.
 */
class Node(
    private val dir: File, val dev: String, val title: String, val board: Boolean,
    private val asset: (String) -> ByteArray?, private val bind: InetAddress? = null, port: Int = PORT,
    private val targets: () -> List<InetAddress> = { broadcasts() }, private val selfAddress: () -> String? = { lanAddress() },
    /** Bu cihazın kendi ağı ayakta mı? Değilse yürüten cihaz kaybolmuş sayılmaz. */
    private val netOk: () -> Boolean = { true },
    /** Yürütülen ya da izlenen her oturumun son hâli; telefon bildirimleri bundan çıkar. */
    private val onSnap: (String) -> Unit = {}, private val onGone: (String) -> Unit = {},
) {
    private class Copy(@Volatile var json: String, @Volatile var url: String, @Volatile var rank: Int = 0) { val room get() = Json.obj(json) }

    private val now = { System.nanoTime() / 1_000_000 }
    // Tür olarak arayüz yazılır: sınıfın kendi keySet() imzası eski Android'de yoktur
    private val rooms: ConcurrentMap<String, Room> = ConcurrentHashMap()
    private val copies: ConcurrentMap<String, Copy> = ConcurrentHashMap()
    private val dead = java.util.Collections.synchronizedMap(LinkedHashMap<String, Boolean>())
    private val found: ConcurrentMap<String, Found> = ConcurrentHashMap()
    private val homes: ConcurrentMap<Conn, String> = ConcurrentHashMap()
    private val follows: ConcurrentMap<String, Follow> = ConcurrentHashMap()
    @Volatile private var stop = false
    /** Diskten yeni okunan oturumlar: ağda daha yenisi olabilir. */
    private val fresh = HashSet<Room>()
    private val startedAt = now()
    private val beacon: () -> Obj? = { found() }
    private val writer = LinkedHashMap<String, String?>()
    val server: HttpServer
    val port get() = server.port
    val url: String? get() = selfAddress()?.let { "http://$it:$port" }

    init {
        dir.mkdirs()
        runCatching { File(dir, "kapali.txt").readLines().takeLast(60).forEach { if (it.isNotBlank()) dead[it] = true } }
        for (f in dir.listFiles().orEmpty()) runCatching {
            if (f.name.startsWith("oturum-")) load(Json.obj(f.readText())).let { rooms[it.id] = it; fresh += it }
            else if (f.name.startsWith("kopya-")) f.readText().let { t -> copies[Json.obj(t.substringAfter('\n')).s("id")] = Copy(t.substringAfter('\n'), t.substringBefore('\n')) }
        }
        server = HttpServer(bind, port, ::page, ::socket)
        loop("mp-saat", 500) { for (r in rooms.values) r.tick() }
        loop("mp-kayit", 300) { flush() }
        loop("mp-evler", 1000) { pushHomes(); net?.let { n -> synchronized(n.room.lock) { n.relay.info(n.room.onlineCount, stepOf(n.room), n.room.host, n.room.door.lock.isNotEmpty(), n.room.hidden) } } }
        loop("mp-nabiz", 3000) { for (r in rooms.values) synchronized(r.lock) { r.conns.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }
        discovery(); Beacon.add(beacon)
    }

    private fun loop(name: String, ms: Long, f: () -> Unit) = thread(isDaemon = true, name = name) { while (!stop) { runCatching { f(); Thread.sleep(ms) }.onFailure { it.printStackTrace(); runCatching { Thread.sleep(ms) } } } }

    /** Şu an oynayan biri var mı ya da başka cihazdaki oyun izleniyor mu? Varsa arka planda da açık kalınır. */
    val busy get() = follows.isNotEmpty() || rooms.values.any { synchronized(it.lock) { it.onlineCount } > 0 }

    fun close() { stop = true; Beacon.remove(beacon); offline(); follows.values.forEach { it.stop() }; server.close(); find?.close(); flush(); rooms.values.forEach { r -> synchronized(r.lock) { r.conns.forEach { it.ws?.close() } } } }

    // Kayıt

    private fun load(m: Obj) = Room.load(m, now, ::changed)
    private fun changed(r: Room) { if (r.closed) { offline(r.id); rooms.remove(r.id); bury(r.id); put("oturum-${r.id}.json", null) } else { val t = Json.write(r.save()); put("oturum-${r.id}.json", t); onSnap(t) } }
    private fun put(name: String, text: String?) = synchronized(writer) { writer[name] = text }
    private fun flush() {
        val l = synchronized(writer) { writer.toList().also { writer.clear() } }
        for ((n, t) in l) { val f = File(dir, n); if (t == null) f.delete() else { val x = File(dir, "$n.yeni"); x.writeText(t); if (!x.renameTo(f)) { f.delete(); x.renameTo(f) } } }
    }
    private fun bury(id: String) {
        if (dead.put(id, true) == null) runCatching { File(dir, "kapali.txt").appendText("$id\n") }
        if (copies.remove(id) != null) put("kopya-$id.json", null)
        follows.remove(id)?.stop(); onGone(id)
    }

    // Online: bu cihazdaki tek bir oturum internete açılır, uzaktakiler yalnız onu görür

    /** Online kurulmak istenen oyun; bu cihazın sayfasında açılan oturum buna bağlanır. */
    @Volatile private var wish: OnlineSpec? = null
    private class Net(val room: Room, val relay: Relay, val chat: Chat = Chat())
    @Volatile private var net: Net? = null
    /** Oyunun 6 haneli kodu; o an ekranda açık olan oturuma aittir. */
    val code = Code(File(dir, "kod.txt"))
    /** Bu cihazın ekranında açık oturum: koddan ve ağdaki aramadan o bulunur. */
    @Volatile private var shown: Room? = null
    private fun found(): Obj? = shown?.takeIf { !it.closed }?.let { r -> synchronized(r.lock) { mapOf("game" to "poly", "port" to port, "q" to "s=${r.id}", "code" to code.text, "name" to r.host, "n" to r.onlineCount, "step" to stepOf(r), "lock" to r.door.lock.isNotEmpty()) } }
    private fun stepOf(r: Room) = r.game.let { g -> if (g == null) "LOBBY" else if (g.over) "OVER" else "PLAY" }

    fun goOnline(s: OnlineSpec?) { if (s != null && wish != null) return; wish = s; if (s == null) offline() }
    private val netLock = Any()
    /** Kilit sırası: [netLock] tutulurken oturum kilidi alınmaz. */
    private fun offline(id: String? = null) {
        val n = synchronized(netLock) { net?.takeIf { id == null || it.room.id == id }?.also { net = null } } ?: return; n.relay.close()
        synchronized(n.room.lock) { n.room.conns.filter { it.guest }.forEach { n.room.drop(it) } }; tellOnline(n.room)
    }

    private fun attach(r: Room) {
        if (r.closed || stop) return; if (shown !== r) { shown = r; r.doorChanged = { tellOnline(r) } }
        val w = wish ?: return; if (net?.room === r) return
        offline(); val far = ConcurrentHashMap<Int, Conn>()
        synchronized(netLock) {
            if (net != null) return
            net = Net(r, Relay(OnlineSpec(w.base, w.game, w.version, "s=${r.id}", w.tls), code, { x -> far[x.id] = Conn(null, true, x::send) }, { i, t -> far[i]?.let { c -> runCatching { guest(r, c, Json.obj(t)) }.onFailure { it.printStackTrace() } } }, { i -> far.remove(i)?.let(r::drop) }) { tellOnline(r) })
        }
        tellOnline(r)
    }
    /** Oyunun kodu, davet bağlantısı ve kapının durumu; şifrenin kendisi yalnız kuranın ekranına gider. */
    private fun onlineText(r: Room, c: Conn): String {
        val n = net?.takeIf { it.room === r }; val j = r.judge(c)
        val m = linkedMapOf<String, Any?>("t" to "online", "code" to if (shown === r) code.text else null, "on" to (c.guest || n?.relay?.on == true), "net" to (n != null), "lock" to if (j) r.door.lock else r.door.lock.isNotEmpty(), "boss" to j)
        n?.relay?.link?.let { m["link"] = it }; if (!c.guest) m["err"] = n?.relay?.error; return Json.write(m)
    }
    private fun tellOnline(r: Room): Unit = synchronized(r.lock) { r.conns.forEach { if (it.page) it.out(onlineText(r, it)) } }
    /** Oturuma yeni bağlanan ya da içeri alınan ekrana kod, sohbet ve kapıdaki istekler. */
    private fun welcome(r: Room, c: Conn): Unit = synchronized(r.lock) {
        if (!c.page) return; c.out(onlineText(r, c)); if (!c.seen) return
        net?.takeIf { it.room === r }?.let { c.out(Json.write(mapOf("t" to "chat", "all" to true, "l" to it.chat.all))) }; if (r.door.waiting && r.judge(c)) c.out(r.door.list())
    }
    private fun chat(r: Room, c: Conn, m: Obj): Unit = synchronized(r.lock) {
        val n = net?.takeIf { it.room === r } ?: return; val s = r.seatOf(c.dev)?.takeIf { c.role == "play" && c.seen } ?: return
        val x = n.chat.add(mapOf("id" to s.id, "name" to s.name, "color" to s.color, "av" to s.av), m.s("x")) ?: return
        val t = Json.write(mapOf("t" to "chat", "l" to listOf(x))); r.conns.forEach { if (it.page) it.out(t) }
    }
    private fun guest(r: Room, c: Conn, m: Obj) { when (m.s("t")) {
        "p" -> Unit
        "chat" -> chat(r, c, m)
        "hello" -> if (m.s("s") == r.id && m.s("role") != "replica") { c.out(TABLE); r.handle(c, m - "url" - "port" - "local"); welcome(r, c) } else c.out("{\"t\":\"none\"}")
        else -> { r.handle(c, m); if (m.s("t") in CREW) tellOnline(r) }
    } }

    // Sayfa

    private fun page(r: Request): Response {
        val any = listOf("Access-Control-Allow-Origin" to "*", "Cache-Control" to "no-store")
        when (r.path) {
            "/info" -> return Response(200, "application/json", Json.write(info()).toByteArray(), any)
            "/tahta.json" -> return Response(200, "application/json", BOARD, any)
            "/sil" -> return Response(200, "text/plain", when (erase(r.query["s"].orEmpty(), r.query["d"].orEmpty())) { null -> "tamam"; NOT_YOURS -> "yok"; else -> "ulasilamadi" }.toByteArray(), any)
            "/snap" -> {
                val x = rooms[r.query["s"]] ?: return Response(404, "text/plain", ByteArray(0))
                if (r.query["pin"] != x.pin) return Response(403, "text/plain", ByteArray(0))
                val body = synchronized(x.lock) { Json.write(x.save()) }
                hand(x, "http://${r.from.hostAddress}:${r.query["port"]}", body)
                return Response(200, "application/json", body.toByteArray(), any)
            }
        }
        val name = when (r.path) { "/", "/index.html" -> "index.html"; else -> r.path.removePrefix("/") }
        val b = if (".." in name) null else asset(name)
        if (b == null) return Response(404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        val type = when (name.substringAfterLast('.')) { "html" -> "text/html; charset=utf-8"; "js" -> "text/javascript; charset=utf-8"; "css" -> "text/css; charset=utf-8"; "json", "webmanifest" -> "application/json"; "svg" -> "image/svg+xml"; "png" -> "image/png"; "ttf" -> "font/ttf"; "ogg" -> "audio/ogg"; "mp3" -> "audio/mpeg"; else -> "application/octet-stream" }
        val h = arrayListOf("Cache-Control" to if (name.endsWith("ttf")) "max-age=86400" else "no-cache")
        if (name == "index.html") {
            // Sunucunun verdiği çerez Safari'de betikle yazılan kayıttan uzun yaşar
            val d = r.query["d"]?.takeIf { it.length in 16..64 && it.all { c -> c.isLetterOrDigit() } } ?: r.cookie("mpdev") ?: newDev()
            h += "Set-Cookie" to "mpdev=$d; Path=/; Max-Age=63072000; SameSite=Lax"
        }
        return Response(200, type, b, h)
    }

    private fun info(): Obj = mapOf("app" to "multipoly", "node" to dev.hashCode(), "port" to port, "title" to title, "board" to board, "rooms" to rooms.values.map { it.info() }, "closed" to synchronized(dead) { dead.keys.toList().takeLast(60) })

    private fun socket(ws: Ws, req: Request) {
        val c = Conn(ws) { ws.send(it) }; var room: Room? = null
        val here = req.from.isLoopbackAddress || req.from.hostAddress == selfAddress(); c.local = here
        try {
            ws.loop { text ->
                val m = runCatching { Json.obj(text) }.getOrNull() ?: return@loop
                runCatching {
                    when (m.s("t")) {
                        "p" -> Unit
                        "home" -> { if (here) { offline(); shown = null }; homes[c] = m.s("dev"); c.dev = m.s("dev"); c.out(homeText(c)) }
                        "price" -> c.out(Json.write(mapOf("t" to "price", "market" to Market(Rules().with(m.o("rules") ?: emptyMap())).toMap())))
                        "create" -> create(m).let { n ->
                            homes.remove(c); c.out(Json.write(mapOf("t" to "opened", "s" to n.id)))
                            // Telefondan kurulan oyunun tahtası, listede bekleyen televizyonda kendiliğinden açılır
                            if (board && !here) homes.keys.firstOrNull { it.local }?.let { tv -> homes.remove(tv); tv.out(Json.write(mapOf("t" to "opened", "s" to n.id, "role" to "board"))) }
                        }
                        "del" -> { val e = erase(m.s("id"), c.dev); c.out(Json.write(if (e == null) mapOf("t" to "deleted") else mapOf("t" to "err", "x" to e))); homeText(c).let { homes[c] = it; c.out(it) } }
                        "open" -> open(c, m, here)
                        "hello" -> {
                            val id = m.s("s"); val r = rooms[id]
                            // Yeni açılan cihaz, aynı oturum başka yerde sürüyor mu diye önce ağa bakar
                            if (r == null) c.out(Json.write(if (dead.containsKey(id)) mapOf("t" to "closed") else elsewhere(id)?.let { mapOf("t" to "moved", "url" to it.url) } ?: mapOf("t" to "none")))
                            else if (now() - startedAt < SETTLE_MS && !checked && r in fresh && elsewhere(id) == null) c.out("{\"t\":\"later\"}")
                            else { homes.remove(c); if (room !== r) room?.drop(c); room = r
                                val u = m["port"]?.let { "http://${req.from.hostAddress}:$it" }
                                if (here) attach(r)
                                r.handle(c, m + mapOf("local" to (here && m.s("role") == "board"), "url" to u)); welcome(r, c) }
                        }
                        "chat" -> room?.let { chat(it, c, m) }
                        else -> room?.let { r -> r.handle(c, m); if (m.s("t") in CREW) tellOnline(r) }
                    }
                }.onFailure { it.printStackTrace() }
            }
        } finally { homes.remove(c); room?.drop(c) }
    }

    // Açılış listesi

    private fun homeList(d: String): List<Obj> {
        val l = LinkedHashMap<String, Obj>()
        for (r in rooms.values) l[r.id] = r.info() + mapOf("where" to "here", "mine" to (r.owner == d), "seat" to (r.seatOf(d) != null))
        for ((id, f) in found) if (id !in l && !dead.containsKey(id)) l[id] = f.info + mapOf("where" to "net", "url" to f.url, "board" to f.board, "mine" to (f.info.i("own") == d.hashCode()))
        for ((id, k) in copies) if (id !in l && !dead.containsKey(id)) k.room.let { m -> l[id] = mapOf("id" to id, "name" to m.s("name"), "names" to m.objs("seats").map { it.s("name") }, "started" to (m["game"] != null), "over" to (m.o("game")?.b("over") == true), "on" to 0, "at" to m.n("updated"), "where" to "copy", "mine" to (d.isNotEmpty() && m.s("owner") == d)) }
        return l.values.sortedByDescending { it.n("at") }
    }
    private fun homeText(c: Conn): String { val u = url; return Json.write(mapOf("t" to "home", "rooms" to homeList(c.dev), "url" to u, "title" to title, "board" to board, "spec" to Rules.spec)) }
    private fun pushHomes() { for ((c, last) in homes) { val t = homeText(c); if (t != last) { homes[c] = t; c.out(t) } } }

    private fun create(m: Obj): Room {
        val pin = m.s("pin").filter { it in '0'..'9' }.takeIf { it.length == 4 } ?: Room.newPin()
        val r = Room(Room.newId(), m.s("name").filter { it >= ' ' }.trim().take(24).ifEmpty { "MultiPoly" }, pin, m.s("dev"), now, ::changed)
        r.created = System.currentTimeMillis(); r.updated = r.created; r.rules = Rules(m.o("rules") ?: emptyMap()); r.setBots(m.i("bots"))
        rooms[r.id] = r; changed(r); return r
    }

    private fun open(c: Conn, m: Obj, here: Boolean) {
        val id = m.s("id"); val f = found[id]
        fun ok() = c.out(Json.write(mapOf("t" to "opened", "s" to id)))
        when {
            rooms.containsKey(id) -> ok()
            // Televizyon tahtayı gösterecekse oyunu da o yürütür; telefon kapansa da oyun sürer
            f != null && here && board && !f.board -> {
                val pin = copies[id]?.room?.s("pin").orEmpty()
                // Kaydı bu cihazda olmayan oyunu tahta olarak izler; kuran onaylar
                if (pin.isEmpty() || !pull(id, f.url, pin)) c.out(Json.write(mapOf("t" to "go", "url" to f.url, "s" to id))) else ok()
            }
            f != null -> c.out(Json.write(mapOf("t" to "go", "url" to f.url, "s" to id)))
            here && copies.containsKey(id) -> { adopt(copies.getValue(id).json, true); ok() }
            else -> c.out("{\"t\":\"none\"}")
        }
    }

    /** Oturumu açılış listesinden siler; yalnız kuran cihaz silebilir. Bağlı herkes listeye döner. Olmadıysa nedenini verir. */
    private fun erase(id: String, d: String): String? {
        if (d.isEmpty()) return NOT_YOURS
        rooms[id]?.let { r -> return synchronized(r.lock) { if (r.owner != d) NOT_YOURS else { if (!r.closed) r.close(); null } } }
        found[id]?.let { f ->
            if (f.info.i("own") != d.hashCode()) return NOT_YOURS
            return when (runCatching { httpGet("${f.url}/sil?s=$id&d=$d", bind) }.getOrNull()) { "tamam" -> { found.remove(id); bury(id); null } "yok" -> NOT_YOURS; else -> "Oyunu yürüten cihaza ulaşılamadı, biraz sonra yeniden dene" }
        }
        copies[id]?.let { k -> if (k.room.s("owner") != d) return NOT_YOURS; bury(id) }
        return null
    }

    // El değiştirme

    private fun elsewhere(id: String): Found? = found[id]?.takeIf { now() - it.at < 12_000 && it.info.i("epoch") > (rooms[id]?.epoch ?: 0) }

    /** Oturumu [json] kaydından burada yürütmeye başlar. */
    private fun adopt(json: String, gather: Boolean, minEpoch: Int = 0): Room {
        val m = Json.obj(json); val r = load(m)
        r.epoch = maxOf(r.epoch, minEpoch) + 1; if (!gather) r.gathering = false
        rooms.put(r.id, r)?.moved(url ?: "")
        follows.remove(r.id)?.stop(); if (copies.remove(r.id) != null) put("kopya-${r.id}.json", null)
        found.remove(r.id); changed(r); return r
    }

    /** Oturumu başka cihazdan alır; o cihaz bağlı herkesi buraya yönlendirir. */
    private fun pull(id: String, from: String, pin: String): Boolean = runCatching {
        val j = httpGet("$from/snap?s=$id&pin=${urlEnc(pin)}&port=$port", bind); val live = (found[id]?.info?.i("on") ?: 0) > 0
        adopt(j, !live, rooms[id]?.epoch ?: 0); true
    }.getOrDefault(false)

    private fun hand(r: Room, to: String, json: String) { offline(r.id); rooms.remove(r.id); r.moved(to); put("oturum-${r.id}.json", null); if (!board) follow(r.id, to, json) }

    /** Aynı oturum iki cihazda birden yürüyorsa tekine iner. İki taraf da aynı kararı verir. */
    private fun reconcile(f: Found) {
        val id = f.info.s("id"); val r = rooms[id] ?: return
        val mine = r.info(); val theirs = f.info
        val a = mine.i("on"); val b = theirs.i("on"); val x = mine.i("epoch"); val y = theirs.i("epoch")
        val stateMine = if (a != b && minOf(a, b) == 0) a > b else if (x != y) x > y else if (mine.i("rev") != theirs.i("rev")) mine.i("rev") > theirs.i("rev") else dev.hashCode() > theirs.i("node")
        val hostMine = if (board != f.board) board else stateMine
        if (hostMine && !stateMine) pull(id, f.url, r.pin)
        else if (!hostMine && stateMine) Unit // Karşı taraf buradan alacak
        else if (!hostMine) hand(r, f.url, synchronized(r.lock) { Json.write(r.save()) })
    }

    // Kopya tutma

    /** Uygulamalı telefon: oyunun kopyasını tutar, yürüten cihaz kaybolunca sırası gelince devralır. */
    fun follow(id: String, url: String, json: String? = null, pin: String = "") {
        if (rooms.containsKey(id) || dead.containsKey(id)) return
        if (json != null) keep(id, json, url)
        synchronized(follows) { val f = follows[id]; if (f != null && !f.done) f.url = url else follows[id] = Follow(id, url, pin.ifEmpty { copies[id]?.room?.s("pin").orEmpty() }) }
    }
    fun unfollow(id: String) { follows.remove(id)?.stop() }
    private fun keep(id: String, json: String, url: String) { val k = copies[id]; if (k != null) { k.json = json; k.url = url } else copies[id] = Copy(json, url); put("kopya-$id.json", "$url\n$json") }

    private inner class Follow(val id: String, @Volatile var url: String, val pin: String) {
        @Volatile var done = false; private var ws: Ws? = null; private var lost = 0L
        fun stop() { done = true; ws?.close() }
        init { thread(isDaemon = true, name = "mp-izle") { while (!done && !stop) { runCatching { once() }; if (!done) { onLost(); Thread.sleep(1500) } } } }

        private fun once() {
            val w = Ws.connect(url, bind); ws = w
            val beat = thread(isDaemon = true) { runCatching { while (!w.closed) { Thread.sleep(3000); w.ping(); if (System.nanoTime() / 1_000_000 - w.lastHeard > Room.DEAD_MS) w.close() } } }
            w.send(Json.write(mapOf("t" to "hello", "s" to id, "role" to "replica", "dev" to dev, "pin" to pin, "port" to port)))
            w.loop { t ->
                val m = Json.obj(t)
                when (m.s("t")) {
                    "snap" -> { lost = 0; val room = m.o("room")!!; val x = Json.write(room); keep(id, x, url); copies[id]?.rank = m.l("hosts").indexOf(dev).coerceAtLeast(0); onSnap(x) }
                    "p" -> lost = 0
                    "closed" -> { done = true; bury(id) }
                    "moved" -> { url = m.s("url"); w.close() }
                    "none", "pin" -> w.close()
                }
            }
            beat.interrupt()
        }

        private fun onLost() {
            if (lost == 0L) lost = now()
            found[id]?.takeIf { now() - it.at < 5000 }?.let { if (it.url != url) url = it.url; return }
            val k = copies[id] ?: return
            if (now() - lost < TAKE_MS + k.rank * 7000L || !netOk()) return
            if (k.room.o("game").let { it == null || it.b("over") }) { if (now() - lost > 600_000) done = true; return }
            // Oyun sürüyordu ve yürüten cihaz gitti: kaldığı yerden buradan devam eder
            done = true; adopt(k.json, false)
        }
    }

    // Ağda arama

    private var find: DatagramSocket? = null
    @Volatile private var checked = false

    private fun discovery() {
        find = runCatching { DatagramSocket(null).apply { reuseAddress = true; bind(InetSocketAddress(this@Node.bind, FIND_PORT)); broadcast = true } }.getOrNull()
        val s = find ?: runCatching { DatagramSocket(null).apply { bind(InetSocketAddress(this@Node.bind, 0)); broadcast = true } }.getOrNull() ?: return
        find = s
        thread(isDaemon = true, name = "mp-dinle") {
            val b = ByteArray(65000)
            while (!stop) runCatching {
                val p = DatagramPacket(b, b.size); s.receive(p); val t = String(b, 0, p.length)
                if (t.startsWith("MPOLY?") && t.substring(6) != dev.hashCode().toString()) { val a = "MPOLY!${Json.write(info())}".toByteArray(); s.send(DatagramPacket(a, a.size, p.socketAddress)) }
                else if (t.startsWith("MPOLY!")) heard(Json.obj(t.substring(6)), p.address)
            }.onFailure { if (!stop) Thread.sleep(200) }
        }
        thread(isDaemon = true, name = "mp-ara") {
            var n = 0
            while (!stop) {
                val q = "MPOLY?${dev.hashCode()}".toByteArray()
                for (a in runCatching(targets).getOrDefault(emptyList())) runCatching { s.send(DatagramPacket(q, q.size, a, FIND_PORT)) }
                val t = now(); found.values.removeAll { t - it.at > 12_000 }
                if (++n >= 3) checked = true
                Thread.sleep(if (n < 4) 700 else if (homes.isNotEmpty() || follows.isNotEmpty()) 2500 else 5000)
            }
        }
    }

    private fun heard(m: Obj, from: InetAddress) {
        if (m.s("app") != "multipoly" || m.i("node") == dev.hashCode()) return
        val u = "http://${from.hostAddress}:${m.i("port", PORT)}"
        for (x in m.l("closed")) if (x is String && !dead.containsKey(x)) { rooms.remove(x)?.let { r -> synchronized(r.lock) { r.close() } }; bury(x) }
        val ids = m.objs("rooms").map { it.s("id") }.toSet()
        found.values.removeAll { it.url == u && it.info.s("id") !in ids }
        for (r in m.objs("rooms")) {
            val f = Found(u, m.i("node").toString(), m.b("board"), r, now()); val id = r.s("id")
            if (dead.containsKey(id)) continue
            val old = found[id]; if (old == null || old.url == u || now() - old.at > 6000 || old.info.i("epoch") <= r.i("epoch")) found[id] = f
            reconcile(f)
        }
    }

    companion object {
        /** Fiyat düzeni ve kurallar; uzak sayfa bunu istek yerine bağlantıdan alır. */
        private val TABLE by lazy { Json.write(mapOf("t" to "tahta", "market" to Market(Rules()).toMap(), "spec" to Rules.spec)) }
        private val BOARD: ByteArray by lazy {
            Json.write(mapOf("market" to Market(Rules()).toMap(), "spec" to Rules.spec)).toByteArray()
        }
        /** Kadroyu ya da yöneticiyi değiştiren istekler. */
        private val CREW = setOf("join", "claim", "leave", "kick", "let")
        private const val NOT_YOURS = "Oyunu yalnız kuran silebilir"
        const val TAKE_MS = 15_000L; const val SETTLE_MS = 3_000L
        private const val HEX = "0123456789abcdef"
        fun newDev() = String(CharArray(32) { HEX[Random.nextInt(16)] })

        private fun nets() = runCatching { NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback && !it.isPointToPoint && !Regex("^(rmnet|ccmni|pdp|tun|ppp|dummy|v4-|p2p|docker|br-|veth).*").matches(it.name) } }.getOrDefault(emptyList())
        fun lanAddress(): String? = nets().sortedBy { when { it.name.startsWith("wlan") -> 0; it.name.startsWith("eth") -> 1; it.name.startsWith("ap") || it.name.startsWith("swlan") -> 2; else -> 3 } }
            .flatMap { it.inetAddresses.toList() }.firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
        fun broadcasts(): List<InetAddress> = nets().flatMap { n -> n.interfaceAddresses.mapNotNull { it.broadcast } } + InetAddress.getByName("255.255.255.255")
    }
}
