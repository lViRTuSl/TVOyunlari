package com.virtus.tombala.poly

import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.random.Random

/** Oyunun 6 haneli kodu. Cihazda saklanır: uygulama kapanıp açılınca aynı kod sürer, kopanlar oyunu yeniden bulur. [owner] kodun bu cihazın olduğunu sunucuya gösteren gizli numaradır. */
class Code(private val file: File? = null) {
    @Volatile var text = ""; private set
    val owner: String
    init {
        val l = runCatching { file?.readLines() }.getOrNull().orEmpty(); owner = l.getOrNull(1)?.takeIf { it.length == 32 } ?: Node.newDev()
        text = l.getOrNull(0)?.takeIf(::valid) ?: ""; if (text.isEmpty()) set(Random.nextInt(100_000, 1_000_000).toString())
    }
    @Synchronized fun set(k: String) { if (k == text || !valid(k)) return; text = k; runCatching { file?.parentFile?.mkdirs(); file?.writeText("$k\n$owner\n") } }
    companion object { fun valid(k: String) = k.length == 6 && k.all { it in '0'..'9' } }
}

/**
 * Oyunun kapısı: isteğe bağlı şifreyi sorar, ilk kez gelen herkesi kuranın onayına çıkarır. Alınan kişi kopup dönünce yeniden sorulmaz.
 * Bütün oyunlar bunu kullanır; denetim oyunu yürüten cihazdadır, sayfa yalnız sorar. Çağıran kilidi kendi tutar.
 */
class Door(private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val changed: () -> Unit) {
    /** Boşsa şifre yok. */
    var lock = ""; private set
    private class Wait(val id: Int, val who: Any, val dev: String, val name: String, val av: Int, val board: Boolean, val far: Boolean, val out: (String) -> Unit, val go: () -> Unit)
    private val waits = LinkedHashMap<Any, Wait>(); private val ok = HashSet<String>(); private val shut = HashMap<String, Long>()
    private var n = 0; private var bad = 0; private var badAt = 0L

    fun setLock(s: String): Boolean { val x = s.filter { it in '0'..'9' }; if (x.isNotEmpty() && x.length !in 4..8) return false; lock = x; changed(); return true }
    fun known(key: String) = key in ok
    fun admit(key: String) { if (key.isNotEmpty()) ok += key }
    /** Oyundan çıkarılan yeniden girmek isterse yine sorulur. */
    fun forget(key: String) { ok -= key }
    val waiting get() = waits.isNotEmpty()
    fun holds(who: Any) = who in waits

    /** Şifre doğru mu? Değilse sorusunu gönderir. Art arda yanlış denenirse kapı bir dakika şifre almaz. */
    fun open(pin: String, out: (String) -> Unit): Boolean {
        if (lock.isEmpty()) return true
        val t = now(); if (t - badAt > 60_000) bad = 0
        if (pin == lock && bad < 12) return true
        if (pin.isNotEmpty()) { bad++; badAt = t }
        out(Json.write(mapOf("t" to "pin", "bad" to pin.isNotEmpty(), "x" to if (bad >= 12) "Çok fazla yanlış şifre girildi, bir dakika bekle" else null))); return false
    }

    /** [who] içeri girmek istiyor; kuran alınca [go] çalışır. [far] başka evden geliyor, [board] yalnız masayı gösterecek bir ekran. */
    fun knock(who: Any, dev: String, name: String, av: Int, board: Boolean, far: Boolean, out: (String) -> Unit, go: () -> Unit) {
        val t = now(); if ((shut[dev] ?: Long.MIN_VALUE) > t) return out(NO)
        if (who !in waits && waits.size >= 12) return out(Json.write(mapOf("t" to "no", "x" to "Şu an kapıda çok kişi var, biraz sonra dene")))
        // Aynı kişi sayfayı yenilediyse eski isteği düşer
        waits.values.firstOrNull { it.dev == dev && it.board == board && it.who !== who }?.let { waits.remove(it.who) }
        waits[who] = Wait(++n, who, dev, clean(name), av, board, far, out, go); out("{\"t\":\"wait\"}"); changed()
    }
    fun gone(who: Any) { if (waits.remove(who) != null) changed() }
    fun answer(id: Int, yes: Boolean) {
        val w = waits.values.firstOrNull { it.id == id } ?: return; waits.remove(w.who)
        if (yes) { shut -= w.dev; admit(if (w.board) "tv:" + w.dev else w.dev); w.go() } else { if (shut.size > 200) shut.clear(); shut[w.dev] = now() + 30_000; w.out(NO) }
        changed()
    }
    /** Kuranın ekranında görünen istekler. */
    fun list(): String = Json.write(mapOf("t" to "knock", "l" to waits.values.map { mapOf("id" to it.id, "name" to it.name, "av" to it.av, "board" to it.board, "far" to it.far) }))
    fun names() = waits.values.map { Triple(it.id, it.name, it.board) }

    companion object {
        private val NO = Json.write(mapOf("t" to "no", "x" to "Kuran bu oyuna almadı"))
        fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
        const val AVATARS = 10
        fun av(m: Obj) = m.i("av", -1).let { if (it in 0 until AVATARS) it else -1 }
    }
}

const val BEACON_PORT = 8772

/** Ev ağında açık bir oyun. */
class LanGame(val url: String, val game: String, val code: String, val name: String, val people: Int, val step: String, val lock: Boolean)

/** Ev ağında oyun arama: açık oyunlar kısa bir soruya kodlarıyla cevap verir. İnternet gerekmez. */
object Beacon {
    /** Bu cihazın yürüttüğü oyunlar; işlev null verirse oyun aramada görünmez. */
    private val rooms = CopyOnWriteArrayList<() -> Obj?>()
    private var ear: DatagramSocket? = null
    private val self = Random.nextInt().toString()

    @Synchronized fun add(r: () -> Obj?) { rooms += r; if (ear == null) listen() }
    @Synchronized fun remove(r: () -> Obj?) { rooms -= r; if (rooms.isEmpty()) { ear?.close(); ear = null } }

    private fun listen() {
        val s = runCatching { DatagramSocket(null).apply { reuseAddress = true; bind(InetSocketAddress(BEACON_PORT)) } }.getOrNull() ?: return; ear = s
        thread(isDaemon = true, name = "oyun-dinle") {
            val b = ByteArray(200)
            while (!s.isClosed) runCatching {
                val p = DatagramPacket(b, b.size); s.receive(p); val q = String(b, 0, p.length).split(' ')
                if (q.size == 3 && q[0] == "TVO?" && q[2] != self) for (r in rooms) { val m = r() ?: continue; if (q[1] == "*" || q[1] == m.s("code")) { val a = "TVO!${Json.write(m)}".toByteArray(); s.send(DatagramPacket(a, a.size, p.socketAddress)) } }
            }.onFailure { if (!s.isClosed) Thread.sleep(200) }
        }
    }

    /** Ağa sorar. [code] verilirse o oyun bulununca hemen döner, verilmezse [ms] boyunca gelen cevapları toplar. */
    fun find(code: String?, ms: Long, targets: List<InetAddress> = Node.broadcasts(), who: String = self): List<LanGame> {
        val l = LinkedHashMap<String, LanGame>(); if (targets.isEmpty()) return emptyList()
        val s = runCatching { DatagramSocket().apply { broadcast = true; soTimeout = 100 } }.getOrNull() ?: return emptyList()
        s.use {
            val q = "TVO? ${code ?: "*"} $who".toByteArray(); val end = System.nanoTime() / 1_000_000 + ms; var next = 0L; val b = ByteArray(2000)
            while (true) {
                val t = System.nanoTime() / 1_000_000; if (t >= end) break
                if (t >= next) { next = t + 300; for (a in targets) runCatching { s.send(DatagramPacket(q, q.size, a, BEACON_PORT)) } }
                val p = DatagramPacket(b, b.size); if (runCatching { s.receive(p) }.isFailure) continue
                val m = runCatching { String(b, 0, p.length).takeIf { it.startsWith("TVO!") }?.let { Json.obj(it.substring(4)) } }.getOrNull() ?: continue
                val u = "http://${p.address.hostAddress}:${m.i("port")}/" + m.s("q").let { x -> if (x.isEmpty()) "" else "?$x" }
                l[u] = LanGame(u, m.s("game"), m.s("code"), m.s("name"), m.i("n"), m.s("step"), m.b("lock")); if (code != null) break
            }
        }
        return l.values.toList()
    }
}
