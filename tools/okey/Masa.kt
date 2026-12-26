import com.virtus.tombala.poly.*
import com.virtus.tombala.okey.*
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** Okey masasını Android'siz çalıştırır: masa <ip> <kayıt klasörü> [tohum]. */
fun main(a: Array<String>) {
    val t = Table(File(a[1]), rnd = Random(a.getOrElse(2) { "5" }.toInt())); val page = File("app/src/main/assets")
    val v = PartyServer(t, { f -> (listOf("okey", "bilgi", "poly") + if (f.startsWith("ses/")) listOf("uno") else emptyList()).map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), OKEY_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
