package com.virtus.tombala.poly

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PolyTest {
    @Test fun rastgeleOyunlar() {
        var bitti = 0
        for (s in 0 until 40) {
            val r = Random(s); val rules = Rules(if (s % 2 == 0) emptyMap() else RULES.filter { it.key != "minutes" }.associate { x -> x.key to x.choices.random(r).first })
            if (PolyFuzz.play(s, rules, 2 + s % 7).first.over) bitti++
        }
        assertTrue("biten $bitti", bitti > 15)
    }

    private fun engine(rules: Obj = emptyMap(), n: Int = 3) = Engine(Rules(mapOf("money" to 0) + rules), List(n) { Pl(it + 1, "O${it + 1}", it, it) }, Random(3)).apply { begin(); turn = 0 }
    private fun Engine.go(a: String) = act(waiting()!!, mapOf("a" to a, "step" to step))
    private fun Engine.dice(a: Int, b: Int) { fixedDice = { a to b } }

    @Test fun paraYazimi() {
        assertEquals(listOf("0 TL", "100 bin TL", "2,5 milyon TL", "3 milyon TL", "1,3 milyon TL", "75 milyon TL", "586,15 milyon TL"), listOf(0, 2, 50, 60, 26, 1500, 11723).map { money(it, 50) })
        assertEquals("1.500 TL", money(1500)); assertEquals("Eski montun cebinden para çıktı. 2,5 milyon TL al.", Market(Rules(mapOf("money" to 1)), 1).cardText(6))
        for (c in 0 until 32) assertTrue(Board.card(c).a !in listOf(25, 40) || Regex("\\d+ TL").findAll(Board.card(c).text).count() > 0)
    }

    /** Eski sürümün kaydı yeni ölçekte açılır; eski ölçekli olay satırı kalmaz. */
    @Test fun eskiKayitCevrilir() {
        val r = Room("ESKI22", "x", "1111", "d".repeat(32), { 0L }, {}); val g = engine(); g.go("roll"); r.game = g; for (q in g.players) r.seats += Seat(q.id, q.name, q.id, q.id, "e".repeat(31) + q.id)
        r.rules = Rules(); val m = r.save().toMutableMap(); m["rules"] = (m["rules"] as Map<*, *>) - "money"; m["game"] = (m["game"] as Map<*, *>) - "mkt" + ("rules" to emptyMap<String, Any>())
        val y = Room.load(Json.obj(Json.write(m)), { 0L }, {}); assertTrue(y.game!!.log.isEmpty()); assertEquals(g.step, y.game!!.step); val k = y.game!!.mk; assertEquals(listOf("Esenler", "3 milyon TL", "75 milyon TL"), listOf(k.squares[1].name, k.money(k.squares[1].price), k.money(k.start)))
    }

    @Test fun piyasa() {
        val d = Market(Rules()); val l = d.squares.filter { it.kind == Kind.LAND }; assertEquals(22, l.map { it.name }.toSet().size)
        assertEquals(l.map { it.price }.sorted(), l.map { it.price }); assertEquals("5,5 milyon TL", d.money(l[0].price)); assertEquals("25 milyon TL", d.money(l[21].price)); assertEquals("Bebek", l[21].name)
        for (a in listOf(10, 55, 200, 1000)) for (b in listOf(50, 250, 1000, 5000)) if (a < b) { val m = Market(Rules().with(mapOf("mMin" to a, "mMax" to b))); val x = m.squares.filter { it.kind == Kind.LAND }
            assertEquals(a * 10, x.first().price); assertEquals(b * 10, x.last().price); for (s in x) assertTrue("${s.name} $a-$b ${s.rent}", s.rent[0] > 0 && s.rent[0] * 2 <= s.rent[1] && s.rent.zipWithNext().all { it.first < it.second })
            assertTrue(m.houseCost.all { it > 0 } && m.amt(1) >= 1 && m.start > 0) }
        assertEquals(55, Rules().with(mapOf("mMin" to 300))["mMin"]); assertEquals(1500, Market(Rules(mapOf("money" to 0))).start)
        // "Caddebostan'a git" kartı yeni sırada da Caddebostan'a götürür
        val g = engine(); g.card = 1; g.phase = Engine.Phase.CARD; g.p(1).pos = 7; g.go("ok"); assertEquals("Caddebostan", g.mk.squares[g.p(1).pos].name)
    }

    /** Süreli oyun: süre dolunca tur tamamlanır, en varlıklı oyuncu birinci olur. */
    @Test fun sureliOyunVarligaGoreBiter() {
        val g = engine(mapOf("minutes" to 60)); repeat(30) { (g.waiting() ?: return@repeat g.closeAuction()).let { g.auto(it) } }
        g.timeUp = true; var k = 0
        while (!g.over && k++ < 60) { val w = g.waiting(); if (w == null) g.closeAuction() else g.auto(w) }
        assertTrue("süre dolunca bitmedi", g.over); val w = g.ranking.map { g.worth(it) }; assertEquals(w.sortedDescending(), w)
    }

    @Test fun satinAlmaKiraVeGrup() {
        val g = engine(); g.dice(1, 2); g.go("roll"); assertEquals(Engine.Phase.BUY, g.phase); g.go("buy"); assertEquals(1440, g.p(1).cash); g.go("end")
        g.dice(1, 2); g.go("roll"); assertEquals(1500 - 4, g.p(2).cash); assertEquals(1444, g.p(1).cash); g.go("end")
        g.owner[1] = 1; assertEquals(8, g.rent(3)); assertEquals(null, g.act(1, mapOf("a" to "build", "p" to 1))); assertTrue(g.act(1, mapOf("a" to "build", "p" to 1)) != null)
        assertEquals(null, g.act(1, mapOf("a" to "build", "p" to 3))); assertEquals(20, g.rent(3))
    }

    @Test fun ucCiftZindan() { val g = engine(); g.pots(); g.dice(2, 2); g.go("roll"); g.skip(); g.dice(3, 3); g.go("roll"); g.skip(); g.dice(1, 1); g.go("roll"); assertEquals(1, g.p(1).jail); assertEquals(JAIL_POS, g.p(1).pos); assertEquals(Engine.Phase.END, g.phase) }
    private fun Engine.pots() { for (i in 0 until 40) if (Board.squares[i].ownable) owner[i] = 1 }
    private fun Engine.skip() { while (phase == Engine.Phase.CARD) go("ok") }

    /** Kart kendi garına götürürse para değişmez; yalnız Başlangıç'tan geçince geçiş parası yatar. */
    @Test fun kendiYerineGidenOdemez() {
        val card = (0 until 32).first { Board.card(it).act == Do.STATION }
        for ((from, to) in listOf(7 to 15, 22 to 25, 36 to 5)) {
            val g = Engine(Rules(), List(3) { Pl(it + 1, "O${it + 1}", it, it) }, Random(3)).apply { begin(); turn = 0 }; g.pots()
            val all = g.players.sumOf { it.cash }; val had = g.p(1).cash; g.p(1).pos = from; g.phase = Engine.Phase.CARD; g.card = card; g.go("ok")
            val pass = if (to < from) g.mk.amt(200) else 0
            assertEquals(to, g.p(1).pos); assertEquals(had + pass, g.p(1).cash); assertEquals(all + pass, g.players.sumOf { it.cash })
            assertEquals(pass > 0, g.log.any { it.type == "salary" }); assertEquals("own", g.log.last { it.type == "own" || it.type == "pay" }.type)
        }
        assertEquals("12 milyon TL", Market(Rules()).let { it.money(it.amt(200)) })
    }

    @Test fun zindandanCikis() {
        val g = engine(); g.pots(); g.p(1).jail = 1; g.p(1).pos = 10
        g.dice(1, 2); g.go("roll"); assertEquals(2, g.p(1).jail); g.go("end"); g.turn = 0; g.go("roll"); g.go("end"); g.turn = 0; g.go("roll")
        assertEquals(0, g.p(1).jail); assertEquals(13, g.p(1).pos); assertEquals(1450, g.p(1).cash)
    }

    @Test fun ikiTeklifVeKarsiTeklif() {
        val g = engine(); g.owner[39] = 1; g.owner[37] = 2
        assertEquals(null, g.act(1, mapOf("a" to "offer", "to" to 2, "gc" to 300, "wp" to listOf(37)))); val id = g.offers[0].id
        assertEquals(null, g.act(2, mapOf("a" to "offer", "to" to 1, "re" to id, "gp" to listOf(37), "wc" to 400))); assertEquals(1, g.offers.size)
        assertEquals(null, g.act(1, mapOf("a" to "accept", "id" to g.offers[0].id))); assertEquals(1, g.owner[37]); assertEquals(1100, g.p(1).cash); assertEquals(1900, g.p(2).cash)
    }

    @Test fun iflasMalvarligiAlacakliyaGecer() {
        val g = engine(); g.owner[39] = 2; g.owner[37] = 2; g.level[39] = 5; g.level[37] = 5; g.owner[1] = 1; g.p(1).cash = 100; g.p(1).pos = 36; g.phase = Engine.Phase.ROLL
        g.dice(1, 2); g.go("roll"); assertEquals(1, g.waiting()); assertTrue(g.debts.isNotEmpty()); g.act(1, mapOf("a" to "broke")); assertTrue(g.p(1).out); assertEquals(2, g.owner[1]); assertEquals(1600, g.p(2).cash); assertEquals(2, g.current.id)
    }

    @Test fun kurallarTaninmayanDegeriAlmaz() { val r = Rules(mapOf("startCash" to 7, "salary" to 400, "x" to 1)); assertEquals(1500, r["startCash"]); assertEquals(400, r["salary"]); assertTrue(Rules().classic) }

    @Test fun kameraQrOkur() {
        val t = "http://192.168.1.35:8770/?s=ABC234&p=4821"; val m = QRCodeWriter().encode(t, BarcodeFormat.QR_CODE, 300, 300)
        val w = 640; val h = 480; val y = ByteArray(w * h * 3 / 2) { 120 }
        for (a in 0 until 300) for (b in 0 until 300) y[(a + 90) * w + b + 170] = if (m[b, a]) 30 else 210.toByte()
        assertEquals(t, QrReader.read(y, w, h))
        // Telefon yan tutulunca kamera karesi döner
        val z = ByteArray(w * h * 3 / 2) { 120 }; for (a in 0 until 300) for (b in 0 until 300) z[(a + 90) * w + b + 170] = if (m[a, 299 - b]) 30 else 210.toByte()
        assertEquals(t, QrReader.read(z, w, h))
    }
}
