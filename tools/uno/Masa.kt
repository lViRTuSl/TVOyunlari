import com.virtus.tombala.poly.*
import com.virtus.tombala.uno.*
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** TVuno masasını Android'siz çalıştırır: masa <ip> <kayıt klasörü> [tohum]. */
fun main(a: Array<String>) {
    val t = Table(File(a[1]), rnd = Random(a.getOrElse(2) { "5" }.toInt())); val page = File("app/src/main/assets")
    val v = PartyServer(t, { f -> listOf("uno", "bilgi", "poly").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), UNO_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
