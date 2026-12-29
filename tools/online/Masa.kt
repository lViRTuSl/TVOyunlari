import com.virtus.tombala.poly.*
import com.virtus.tombala.okey.OKEY_PORT
import com.virtus.tombala.quiz.*
import com.virtus.tombala.scrub.*
import com.virtus.tombala.uno.UNO_PORT
import java.io.File
import kotlin.random.Random

/** Giriş denemesi: oyunları yürüten cihazın masaları. masa <sunucu adresi ya da -> <kayıt klasörü>. Girişe "kapat" yazınca internetten çekilir, "bul <kod>" yazınca ağda arar. */
fun main(a: Array<String>) {
    // Masaüstü Java'nın varsayılan ad denetimi hep "hayır" der (Android'inki gerçekten bakar); gerçek sunucuda denerken sertifikadaki ada burada bakılır
    javax.net.ssl.HttpsURLConnection.setDefaultHostnameVerifier { h, x -> (x.peerCertificates[0] as java.security.cert.X509Certificate).subjectAlternativeNames.orEmpty().any { val n = "${it[1]}"; n == h || n.startsWith("*.") && h.substringAfter('.') == n.drop(2) } }
    val page = File("app/src/main/assets"); fun dir(n: String) = File(a[1], n).apply { mkdirs() }
    val lan = a.getOrNull(2) ?: Node.lanAddress() ?: java.net.InetAddress.getLocalHost().hostAddress
    fun serve(g: PartyGame, port: Int, kind: String, vararg d: String) = PartyServer(g, { f -> d.map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, null, port, kind, File(dir(kind), "kod.txt")) { lan }
    val own = Own(File(dir("scrub"), "bizim.txt"))
    val l = listOf("uno" to serve(com.virtus.tombala.uno.Table(dir("uno"), rnd = Random(5)), UNO_PORT, "uno", "uno", "bilgi", "poly"), "okey" to serve(com.virtus.tombala.okey.Table(dir("okey"), rnd = Random(5)), OKEY_PORT, "okey", "okey", "bilgi", "poly", "uno"),
        "scrub" to serve(Table(dir("scrub"), Dict(Lang.TR, { File(page, "scrub/tr.$it").readBytes() }, own), own, rnd = Random(5)), SCRUB_PORT, "scrub", "scrub", "bilgi", "poly", "uno", "okey", "tabu"),
        "bilgi" to serve(Quiz(dir("bilgi"), { Bank.open(File(page, "bilgi/sorular.bin").readBytes()) }, rnd = Random(5)), QUIZ_PORT, "bilgi", "bilgi", "poly"),
        "tabu" to serve(com.virtus.tombala.tabu.Table(dir("tabu"), com.virtus.tombala.tabu.Cards(dir("tabu"), { File("kartlar/tabu.txt").readText() }) { null }), com.virtus.tombala.tabu.TABU_PORT, "tabu", "tabu", "bilgi", "poly", "uno"))
    val n = Node(dir("poly"), "a".repeat(32), "Kuran", true, { f -> listOf("poly", "bilgi").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, targets = { emptyList() }, selfAddress = { if (a[0] == "-") "127.0.0.1" else lan })
    fun up() { if (a[0] != "-") { l.forEach { (g, s) -> s.goOnline(OnlineSpec(a[0], g, "deneme")) }; n.goOnline(OnlineSpec(a[0], "poly", "deneme")) } }
    up(); println("hazir $lan " + (l.map { it.first to it.second.code.text } + ("poly" to n.code.text)).joinToString(" ") { "${it.first}=${it.second}" })
    while (true) { val s = readLine() ?: break; if (s == "kapat") { l.forEach { it.second.goOnline(null) }; n.goOnline(null) } else if (s == "ac") up()
        else if (s.startsWith("bul ")) println("bulundu " + Beacon.find(s.drop(4).takeIf { it != "*" }, 1200, who = "baska").joinToString(" ") { "${it.game}|${it.url}|${it.code}|${it.name}|${it.people}|${it.step}|${it.lock}" }) }
}
