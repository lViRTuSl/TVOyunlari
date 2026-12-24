package com.virtus.tombala.poly

enum class Kind { START, LAND, STATION, UTILITY, TAX, LUCK, LOCAL, JAIL, PARK, GOJAIL }

/** Tahtadaki bir kare. [group]: renk grubu 0-7. [rent]: arsa, tam grup hariç 1-4 ev, otel. */
class Square(val kind: Kind, val name: String, val price: Int = 0, val group: Int = -1, val rent: List<Int> = emptyList()) {
    val ownable get() = kind == Kind.LAND || kind == Kind.STATION || kind == Kind.UTILITY
}

/** Kartın yaptığı iş. [a] ve [b] anlamı [Do]'ya göre değişir. */
enum class Do { MONEY, GOTO, BACK, STATION, UTILITY, JAIL, FREE, REPAIR, EACH }
class Card(val text: String, val act: Do, val a: Int = 0, val b: Int = 0)

const val START_POS = 0
const val JAIL_POS = 10

object Board {
    private fun land(n: String, p: Int, g: Int, vararg r: Int) = Square(Kind.LAND, n, p, g, r.asList())
    private fun station(n: String) = Square(Kind.STATION, n, 200)
    private val luck = Square(Kind.LUCK, "Kısmet")
    private val local = Square(Kind.LOCAL, "Muhtarlık")

    val squares: List<Square> = listOf(
        Square(Kind.START, "Başlangıç"),
        land("Esenler", 60, 0, 2, 10, 30, 90, 160, 250), local,
        land("Bağcılar", 60, 0, 4, 20, 60, 180, 320, 450),
        Square(Kind.TAX, "Gelir Vergisi", 200), station("Haydarpaşa Garı"),
        land("Ümraniye", 100, 1, 6, 30, 90, 270, 400, 550), luck,
        land("Pendik", 100, 1, 6, 30, 90, 270, 400, 550),
        land("Kartal", 120, 1, 8, 40, 100, 300, 450, 600),
        Square(Kind.JAIL, "Yedikule Zindanı"),
        land("Eyüpsultan", 140, 2, 10, 50, 150, 450, 625, 750), Square(Kind.UTILITY, "Elektrik İdaresi", 150),
        land("Fatih", 140, 2, 10, 50, 150, 450, 625, 750),
        land("Balat", 160, 2, 12, 60, 180, 500, 700, 900), station("Sirkeci Garı"),
        land("Üsküdar", 180, 3, 14, 70, 200, 550, 750, 950), local,
        land("Kuzguncuk", 180, 3, 14, 70, 200, 550, 750, 950),
        land("Çengelköy", 200, 3, 16, 80, 220, 600, 800, 1000),
        Square(Kind.PARK, "Çay Bahçesi"),
        land("Kadıköy", 220, 4, 18, 90, 250, 700, 875, 1050), luck,
        land("Moda", 220, 4, 18, 90, 250, 700, 875, 1050),
        land("Caddebostan", 240, 4, 20, 100, 300, 750, 925, 1100), station("Karaköy İskelesi"),
        land("Beyoğlu", 260, 5, 22, 110, 330, 800, 975, 1150),
        land("Cihangir", 260, 5, 22, 110, 330, 800, 975, 1150), Square(Kind.UTILITY, "Su İdaresi", 150),
        land("Galata", 280, 5, 24, 120, 360, 850, 1025, 1200),
        Square(Kind.GOJAIL, "Zindana Git"),
        land("Şişli", 300, 6, 26, 130, 390, 900, 1100, 1275),
        land("Beşiktaş", 300, 6, 26, 130, 390, 900, 1100, 1275), local,
        land("Ortaköy", 320, 6, 28, 150, 450, 1000, 1200, 1400), station("Eminönü İskelesi"), luck,
        land("Nişantaşı", 350, 7, 35, 175, 500, 1100, 1300, 1500), Square(Kind.TAX, "Lüks Vergisi", 100),
        land("Bebek", 400, 7, 50, 200, 600, 1400, 1700, 2000),
    )
    val houseCost = listOf(50, 50, 100, 100, 150, 150, 200, 200)
    fun groupOf(i: Int): List<Int> = squares.indices.filter { squares[it].kind == squares[i].kind && squares[it].group == squares[i].group }

    /** Kısmet kartları. Metinler bize özgüdür. */
    val luckCards = listOf(
        Card("Trafik birden açıldı! Doğruca Başlangıç'a git.", Do.GOTO, 0),
        Card("Caddebostan sahilinde bisiklet turu var. Caddebostan'a git.", Do.GOTO, 24),
        Card("Eyüpsultan'da teleferik kuyruğu bitmiş. Eyüpsultan'a git.", Do.GOTO, 11),
        Card("Faturayı yanlış kapıya bırakmışlar. En yakın idareye git; sahibi varsa zarı yeniden at, her sayı için 10 TL öde.", Do.UTILITY),
        Card("Vapuru kıl payı yakaladın. En yakın gar ya da iskeleye git; sahibi varsa iki kat öde.", Do.STATION),
        Card("Aktarma hakkın bitmek üzere. En yakın gar ya da iskeleye git; sahibi varsa iki kat öde.", Do.STATION),
        Card("Eski montun cebinden para çıktı. 50 TL al.", Do.MONEY, 50),
        Card("Bekçi hemşehrin çıktı. Bu kart seni zindandan bir kez çıkarır.", Do.FREE),
        Card("Navigasyon yanlış sokağa soktu. Üç kare geri git.", Do.BACK, 3),
        Card("Martının simidini çaldın, martı şikâyetçi oldu. Doğruca zindana git.", Do.JAIL),
        Card("Mantolama günü geldi. Her ev için 25 TL, her otel için 100 TL öde.", Do.REPAIR, 25, 100),
        Card("Boş yolda acele ettin, radar gülümsedi. 15 TL öde.", Do.MONEY, -15),
        Card("Haydarpaşa'da nostalji treni kalkıyor. Haydarpaşa Garı'na git.", Do.GOTO, 5),
        Card("Boğaz'a karşı kahvaltı daveti aldın. Bebek'e git.", Do.GOTO, 39),
        Card("Apartman yöneticisi seçildin, tatlılar senden. Her oyuncuya 50 TL öde.", Do.EACH, -50),
        Card("Çektiğin gün batımı fotoğrafı takvime kapak oldu. 150 TL al.", Do.MONEY, 150),
    )
    /** Muhtarlık kartları. */
    val localCards = listOf(
        Card("Muhtar ikametgâhını Başlangıç'a almış. Başlangıç'a git.", Do.GOTO, 0),
        Card("Banka memuru bir sıfır fazla basmış, sesini çıkarmadın. 200 TL al.", Do.MONEY, 200),
        Card("Kedi evde vazoyu devirdi. 50 TL öde.", Do.MONEY, -50),
        Card("Balkon domateslerin pazarda kapışıldı. 50 TL al.", Do.MONEY, 50),
        Card("Muhtar araya girdi. Bu kart seni zindandan bir kez çıkarır.", Do.FREE),
        Card("Gece yarısı matkap çalıştırdın, bütün apartman imza topladı. Doğruca zindana git.", Do.JAIL),
        Card("Altın gününde sıra sende. 100 TL al.", Do.MONEY, 100),
        Card("Aidat fazlası iade ediliyor. 20 TL al.", Do.MONEY, 20),
        Card("Bugün doğum günün! Her oyuncudan 10 TL al.", Do.EACH, 10),
        Card("Yıllardır yatan depozito geri geldi. 100 TL al.", Do.MONEY, 100),
        Card("Kombi kışın tam ortasında bozuldu. 100 TL öde.", Do.MONEY, -100),
        Card("Çocuğun servis parası geldi çattı. 50 TL öde.", Do.MONEY, -50),
        Card("Turistlere yol tarif ettin, bahşiş bıraktılar. 25 TL al.", Do.MONEY, 25),
        Card("Kaldırım yenileniyor. Her ev için 40 TL, her otel için 115 TL öde.", Do.REPAIR, 40, 115),
        Card("Mahalle tavla turnuvasında ikinci oldun. 10 TL al.", Do.MONEY, 10),
        Card("Büyük halan sana antika sandığını bıraktı. 100 TL al.", Do.MONEY, 100),
    )
    fun cardText(id: Int, real: Boolean) = card(id).text.replace(Regex("(\\d+) TL")) { money(it.groupValues[1].toInt(), real) }
    fun card(id: Int): Card = if (id < 16) luckCards[id] else localCards[id - 16]
}
