import com.virtus.tombala.poly.*
import com.virtus.tombala.okey.OKEY_PORT
import com.virtus.tombala.scrub.*
import com.virtus.tombala.uno.UNO_PORT
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** Online denemesi: kuran evin dört masası, hepsi aktarma sunucusunda. masa <sunucu adresi> <kayıt klasörü>; girişe "kapat" yazınca listeden çekilir. */
fun main(a: Array<String>) {
    // Masaüstü Java'nın varsayılan ad denetimi hep "hayır" der (Android'inki gerçekten bakar); gerçek sunucuda denerken sertifikadaki ada burada bakılır
    javax.net.ssl.HttpsURLConnection.setDefaultHostnameVerifier { h, x -> (x.peerCertificates[0] as java.security.cert.X509Certificate).subjectAlternativeNames.orEmpty().any { val n = "${it[1]}"; n == h || n.startsWith("*.") && h.substringAfter('.') == n.drop(2) } }
    val page = File("app/src/main/assets"); val ip = InetAddress.getByName("127.0.0.1"); fun dir(n: String) = File(a[1], n).apply { mkdirs() }
    fun serve(g: PartyGame, port: Int, vararg d: String) = PartyServer(g, { f -> d.map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, ip, port) { "127.0.0.1" }
    fun spec(g: String, n: String) = OnlineSpec(a[0], g, n, "4821", "deneme")
    val own = Own(File(dir("scrub"), "bizim.txt"))
    val l = listOf("uno" to serve(com.virtus.tombala.uno.Table(dir("uno"), rnd = Random(5)), UNO_PORT, "uno", "bilgi", "poly"), "okey" to serve(com.virtus.tombala.okey.Table(dir("okey"), rnd = Random(5)), OKEY_PORT, "okey", "bilgi", "poly", "uno"),
        "scrub" to serve(Table(dir("scrub"), Dict(Lang.TR, { File(page, "scrub/tr.$it").readBytes() }, own), own, rnd = Random(5)), SCRUB_PORT, "scrub", "bilgi", "poly", "uno", "okey", "tabu"))
    l.forEach { (g, s) -> s.goOnline(spec(g, "Deneme $g")) }
    val n = Node(dir("poly"), "a".repeat(32), "Kuran", true, { f -> listOf("poly", "bilgi").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, ip, targets = { emptyList() }, selfAddress = { "127.0.0.1" }); n.goOnline(spec("poly", "Deneme poly"))
    println("hazir")
    while (true) if ((readLine() ?: break) == "kapat") { l.forEach { it.second.goOnline(null) }; n.goOnline(null) }
}
