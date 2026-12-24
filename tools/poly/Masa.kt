import com.virtus.tombala.poly.*
import java.io.File
import java.net.InetAddress

/** MultiPoly'yi Android'siz çalıştırır: masa <ip> <kayıt klasörü> <tahta|telefon> <sayfa klasörü> <diğer ip,ip…> [cihaz no] */
fun main(a: Array<String>) {
    val ip = a[0]; val page = File(a[3])
    val n = Node(File(a[1]), a.getOrElse(5) { "dev${ip.replace(".", "x")}aaaaaaaaaaaa" }, "Cihaz $ip", a[2] == "tahta", { f -> (File(page, f).takeIf { it.isFile } ?: File("app/src/main/res/font", f).takeIf { it.isFile })?.readBytes() }, InetAddress.getByName(ip), PORT,
        { a[4].split(",").filter { it.isNotEmpty() }.map { InetAddress.getByName(it) } }, { ip }, onSnap = { Json.obj(it).s("id") }, onGone = { println("kapandi $it") })
    println("hazir ${n.url}")
    // Uygulamanın köprüsü yerine: "izle <oturum> <adres> <şifre>"
    while (true) { val l = readLine()?.split(" ") ?: break; if (l[0] == "izle") n.follow(l[1], l[2], pin = l[3]); if (l[0] == "kur") kur(n, l[1], Json.obj(l.drop(2).joinToString(" "))) }
    Thread.sleep(Long.MAX_VALUE)
}

/** Denemede masayı istenen duruma getirir: boş tahta + [m] içindekiler; "pl" oyuncu değerleri, "zar" sırayla gelecek zarlar. */
@Suppress("UNCHECKED_CAST")
fun kur(n: Node, id: String, m: Obj) {
    val r = (Node::class.java.getDeclaredField("rooms").apply { isAccessible = true }.get(n) as Map<String, Room>).getValue(id)
    synchronized(r.lock) {
        val g = r.game!!; val pl = m.o("pl") ?: emptyMap()
        val base = g.save() + mapOf("owner" to List(40) { -1 }, "level" to List(40) { 0 }, "mort" to List(40) { false }, "turn" to 0, "phase" to "ROLL", "dice" to listOf(0, 0), "doubles" to 0, "again" to false, "card" to -1, "pm" to 0, "debts" to emptyList<Any>(), "aq" to emptyList<Any>(), "au" to null, "offers" to emptyList<Any>(), "over" to false, "ranking" to emptyList<Any>(), "fallen" to emptyList<Any>(), "up" to false) +
            mapOf("step" to g.step + 1, "decks" to listOf((0 until 16).toList(), (16 until 32).toList()), "players" to g.players.map { q -> mapOf("id" to q.id, "name" to q.name, "color" to q.color, "piece" to q.piece, "cash" to 1500, "pos" to 0, "jail" to 0, "free" to emptyList<Any>(), "out" to false, "lap" to 1) + (pl.o(q.id.toString()) ?: emptyMap()) }) + (m - listOf("pl", "zar"))
        val z = m.l("zar").map { d -> (d as List<*>).map { (it as Number).toInt() } }.toMutableList()
        r.game = Engine.load(Json.obj(Json.write(base))).also { e -> if (z.isNotEmpty()) e.fixedDice = { val d = z.removeAt(0); if (z.isEmpty()) e.fixedDice = null; d[0] to d[1] } }
        Room::class.java.getDeclaredMethod("touch", Boolean::class.java).apply { isAccessible = true }.invoke(r, true)
    }
}

/** Ekran denemesi için yarısı oynanmış bir oturum kaydeder: Demo <klasör> <tohum> <adım> <kişi> */
object Demo {
    @JvmStatic fun main(a: Array<String>) {
        val g = PolyFuzz.play(a[1].toInt(), Rules(mapOf("minutes" to 90, "money" to (a.getOrNull(4)?.toInt() ?: 1))), a[3].toInt(), a[2].toInt(), false).first
        // Görüntüler dolu bir masa göstersin: üç renk grubu tamamlanmış, üstünde evler var
        if (a[2].toInt() > 1) { for (i in 0 until 40) g.mort[i] = i == 8; for ((w, l) in listOf(4 to listOf(1 to 3, 3 to 2), 1 to listOf(16 to 2, 18 to 2, 19 to 3), 2 to listOf(37 to 1, 39 to 2), 3 to listOf(21 to 5, 23 to 4, 24 to 4))) for ((i, v) in l) { g.owner[i] = w; g.level[i] = v } }
        val r = Room("DEMO23", "Salon oyunu", "4821", "tv".repeat(16), { 0L }, {}); val names = listOf("Ayşe", "Mehmet", "Zeynep", "Can", "Çağrı", "Gülşah", "Dede", "İrem")
        g.players.forEachIndexed { i, q -> q.name = names[i]; q.color = i; q.piece = i; r.seats += Seat(q.id, q.name, i, i, "abcdefgh"[i].toString().repeat(32)) }
        r.game = g; r.rules = g.rules; r.created = System.currentTimeMillis(); r.updated = r.created; r.epoch = 1
        File(a[0]).mkdirs(); File(a[0], "oturum-DEMO23.json").writeText(Regex("\\bO([1-8])\\b").replace(Json.write(r.save())) { names[it.groupValues[1].toInt() - 1] }); println("bitti ${g.over} yapi ${g.level.sum()} ${g.phase} borc ${g.debts.size} artirma ${g.auction != null} cikan ${g.players.count { it.out }}")
    }
}
