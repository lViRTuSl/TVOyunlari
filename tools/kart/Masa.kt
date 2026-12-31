import com.virtus.tombala.kart.*
import com.virtus.tombala.poly.PartyServer
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** Batak ya da Pis Yedili masasını Android'siz çalıştırır: masa <ip> <kayıt klasörü> <batak|pis> [tohum]. */
fun main(a: Array<String>) {
    val kind = if (a[2] == "pis") PisKind else BatakKind; val page = File("app/src/main/assets")
    val t = Table(kind, File(a[1]), rnd = Random(a.getOrElse(3) { "5" }.toInt()))
    val v = PartyServer(t, { f -> listOf(kind.key, "iskambil", "bilgi", "poly", "uno").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), if (kind == PisKind) PIS_PORT else BATAK_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
