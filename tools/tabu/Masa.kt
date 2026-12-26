import com.virtus.tombala.poly.*
import com.virtus.tombala.tabu.*
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** TabuTV masasını Android'siz çalıştırır: masa <ip> <kayıt klasörü> [tohum]. */
fun main(a: Array<String>) {
    val dir = File(a[1]); val page = File("app/src/main/assets")
    val t = Table(dir, Cards(dir, { File("kartlar/tabu.txt").readText() }), rnd = Random(a.getOrElse(2) { "5" }.toInt()))
    val v = PartyServer(t, { f -> listOf("tabu", "bilgi", "poly", "uno").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), TABU_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
