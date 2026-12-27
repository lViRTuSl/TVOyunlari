import com.virtus.tombala.poly.*
import com.virtus.tombala.scrub.*
import java.io.File
import java.net.InetAddress
import kotlin.random.Random

/** scrubTV masasını Android'siz çalıştırır: masa <ip> <kayıt klasörü> <tohum> <tr|en>. */
fun main(a: Array<String>) {
    val lang = Lang.of(a[3]); val page = File("app/src/main/assets"); val dir = File(a[1]).apply { mkdirs() }; val own = Own(File(dir, "bizim.txt"))
    val t = Table(dir, Dict(lang, { File(page, "scrub/${lang.code}.$it").readBytes() }, own), own, rnd = Random(a[2].toInt()))
    val v = PartyServer(t, { f -> (listOf("scrub", "bilgi", "poly") + if (f.startsWith("ses/")) listOf("uno", "okey", "tabu") else emptyList()).map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), if (lang.tr) SCRUB_PORT else SCRUB_EN_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
