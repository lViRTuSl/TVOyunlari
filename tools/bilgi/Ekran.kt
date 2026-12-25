import com.virtus.tombala.quiz.*
import java.io.File
import java.net.InetAddress

/** Oyunu Android'siz çalıştırır: ekran <ip> <kayıt klasörü>. Ekran denemesi herkese açık dala görüntü koyduğu için paketteki sorular değil, buradaki örnekler kullanılır. */
fun main(a: Array<String>) {
    val s = """
0|1|1|Bir haftada kaç gün vardır?|5|7|8|10
0|2|0|Trafik ışığında “geç” anlamına gelen renk hangisidir?|Yeşil|Mavi|Sarı|Mor
0|5|2|Misafire kolonya tutmak hangi durumda alışılmış bir ikramdır?|Uçak kalkarken|Sınavda|Ev ziyaretinde|Maç arasında
0|8|3|Kargo poşetlerinde kullanılan, basınca patlayan hava dolu koruyucu ambalaja günlük dilde ne ad verilir?|Hava yastıklı taşıma kutusu|Çift katlı oluklu mukavva|Köpük dolgulu streç film|Patpat naylonu
1|1|0|Ankara hangi ülkenin başkentidir?|Türkiye|Yunanistan|Bulgaristan|Gürcistan
1|4|2|Pamukkale travertenleri hangi ilimizdedir?|Aydın|Muğla|Denizli|Burdur
1|7|1|Türkiye'nin yüzölçümü en büyük gölü olan ve suyu sodalı olduğu için içinde kendine özgü inci kefali yaşayan göl hangisidir?|Tuz Gölü|Van Gölü|Beyşehir Gölü|İznik Gölü
2|1|3|Güneş sistemimizde halkalarıyla tanınan gezegen hangisidir?|Mars|Venüs|Merkür|Satürn
2|4|0|Suyun kimyasal formülü hangisidir?|H₂O|CO₂|NaCl|O₂
2|8|1|Bir üçgenin iç açılarının toplamı kaç derecedir?|90|180|270|360
3|2|2|Keloğlan hangi türdeki anlatıların kahramanıdır?|Destan|Fıkra|Masal|Gazete
3|6|0|“İnce Memed” romanının yazarı kimdir?|Yaşar Kemal|Orhan Kemal|Kemal Tahir|Fakir Baykurt
4|2|1|Bağlama hangi tür bir çalgıdır?|Üflemeli|Telli|Vurmalı|Tuşlu
4|6|3|Piyanoda siyah ve beyaz tuşların toplam sayısı kaçtır?|61|72|80|88
5|1|2|Futbolda bir takım sahaya kaç oyuncuyla çıkar?|9|10|11|12
5|6|1|Basketbolda çizginin gerisinden atılan uzak şut kaç sayı değerindedir?|2|3|4|5"""
    val l = s.trim().lines().map { it.replace('|', '\t') }
    val q = Quiz(File(a[1]), { Bank.of(l) }); val page = File("app/src/main/assets")
    val v = QuizServer(q, { f -> listOf("bilgi", "poly").map { File(page, "$it/$f") }.firstOrNull { it.isFile }?.readBytes() }, InetAddress.getByName(a[0]), QUIZ_PORT) { a[0] }
    println("hazir ${v.port}"); Thread.sleep(Long.MAX_VALUE)
}
