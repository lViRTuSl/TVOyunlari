import com.virtus.tombala.poly.*
import java.io.File
import java.net.InetAddress

/** MultiPoly'yi Android'siz çalıştırır: masa <ip> <kayıt klasörü> <tahta|telefon> <sayfa klasörü> <diğer ip,ip…> [cihaz no] */
fun main(a: Array<String>) {
    val ip = a[0]; val page = File(a[3])
    val n = Node(File(a[1]), a.getOrElse(5) { "dev${ip.replace(".", "x")}aaaaaaaaaaaa" }, "Cihaz $ip", a[2] == "tahta", { f -> (File(page, f).takeIf { it.isFile } ?: File("app/src/main/res/font", f).takeIf { it.isFile })?.readBytes() }, InetAddress.getByName(ip), PORT,
        { a[4].split(",").filter { it.isNotEmpty() }.map { InetAddress.getByName(it) } }, { ip }, onSnap = { println("kopya ${it.s("id")} ${it.i("rev")}") }, onGone = { println("kapandi $it") })
    println("hazir ${n.url}")
    // Uygulamanın köprüsü yerine: "izle <oturum> <adres> <şifre>"
    while (true) { val l = readLine()?.split(" ") ?: break; if (l[0] == "izle") n.follow(l[1], l[2], pin = l[3]) }
    Thread.sleep(Long.MAX_VALUE)
}

/** Ekran denemesi için yarısı oynanmış bir oturum kaydeder: Demo <klasör> <tohum> <adım> <kişi> */
object Demo {
    @JvmStatic fun main(a: Array<String>) {
        val g = PolyFuzz.play(a[1].toInt(), Rules(mapOf("minutes" to 90)), a[3].toInt(), a[2].toInt(), false).first
        val r = Room("DEMO23", "Salon oyunu", "4821", "tv".repeat(16), { 0L }, {}); val names = listOf("Ayşe", "Mehmet", "Zeynep", "Can", "Çağrı", "Gülşah", "Dede", "İrem")
        g.players.forEachIndexed { i, q -> q.name = names[i]; q.color = i; q.piece = i; r.seats += Seat(q.id, q.name, i, i, "abcdefgh"[i].toString().repeat(32)) }
        r.game = g; r.rules = g.rules; r.created = System.currentTimeMillis(); r.updated = r.created; r.epoch = 1
        File(a[0]).mkdirs(); File(a[0], "oturum-DEMO23.json").writeText(Json.write(r.save())); println("bitti ${g.over} yapi ${g.level.sum()} ${g.phase} borc ${g.debts.size} artirma ${g.auction != null} cikan ${g.players.count { it.out }}")
    }
}
