package com.virtus.tombala.kart

import com.virtus.tombala.poly.Json
import com.virtus.tombala.poly.Obj
import com.virtus.tombala.poly.PartyLink
import com.virtus.tombala.poly.objs
import com.virtus.tombala.poly.s
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class KartTest {
    /** Robotlar her türü rastgele ayarlarla bitirir; araya giren kayıt ve yükleme durumu değiştirmez. */
    @Test fun robotsFinish() {
        for (kind in listOf(BatakKind, PisKind)) for (mode in kind.modes.indices) for (s in 0 until 60) {
            val rnd = Random(s * 7 + mode); var m: Obj = mapOf("mode" to mode, "level" to s % 3); if (s % 2 == 1) m = m + kind.opts.associate { it.key to it.vals.random(rnd) }
            val r = Rules(kind, m); val n = rnd.nextInt(r.info.min, r.info.max + 1); var g = kind.deal(r, n, rnd, rnd.nextInt(n)); var k = 0
            while (!g.over) {
                val i = g.waiting().single(); if (++k % 40 == 0) { val j = Json.write(g.save()); g = kind.load(r, Json.obj(j), rnd); assertEquals(j, Json.write(g.save())) }
                g.tip(i); assertNull("${kind.key} $mode $s", g.act(i, g.move(i, r.level))); assertTrue("bitmedi ${kind.key} $mode $s", k < 6000)
            }
            if (g is Batak) assertEquals(if (mode == 2 || mode < 2) 13 else 48 / n, g.took.sum()) else assertEquals(0, g.gains().min())
        }
    }

    private fun batak(m: Obj, hands: List<List<Int>>, trump: Int, dealer: Int = 3, bids: List<Int> = listOf(5, 0, 0, 0)): Batak {
        val r = Rules(BatakKind, m); return Batak(r, 4, Random(1), mapOf("n" to 4, "hands" to hands, "cur" to 0, "phase" to "PLAY", "dealer" to dealer, "bidder" to 0, "high" to 5, "trump" to trump, "bids" to bids, "took" to listOf(0, 0, 0, 0)))
    }
    private fun play(c: Int): Obj = mapOf("t" to "play", "c" to c)

    @Test fun batakRules() {
        val h = listOf(listOf(card(0, 5), card(1, 5)), listOf(card(1, 3), card(1, 9), card(0, 2)), listOf(card(2, 4), card(0, 3), card(0, 9)), listOf(card(2, 5), card(0, 6), card(0, 10)))
        val g = batak(mapOf("mode" to 0), h, 0)
        assertEquals("Koz daha çıkmadı, başka renkle aç", g.act(0, play(card(0, 5)))); assertNull(g.act(0, play(card(1, 5))))
        // Renge uyulur, geçebiliyorsa büyütülür
        assertEquals("Elinde büyüğü var, büyütmelisin", g.act(1, play(card(1, 3)))); assertEquals("Kupa atmalısın", g.act(1, play(card(0, 2)))); assertNull(g.act(1, play(card(1, 9))))
        // Renk yoksa koz, koz atıldıysa büyüğü
        assertEquals("Kupa yok, koz atmalısın", g.act(2, play(card(2, 4)))); assertNull(g.act(2, play(card(0, 9))))
        assertEquals("Daha büyük kozun var, onu atmalısın", g.act(3, play(card(0, 6)))); assertNull(g.act(3, play(card(0, 10))))
        assertEquals(3, g.cur); assertEquals(1, g.took[3]); assertTrue(g.opened)
        // Eşlide ortağın aldığı eli kesmek zorunlu değil
val o = listOf(h[0], listOf(card(1, 3)), h[2], h[3]); val e = batak(mapOf("mode" to 1), o, 0); e.act(0, play(card(1, 5))); e.act(1, play(card(1, 3))); assertEquals(3, e.legal(2).size)
        val f = batak(mapOf("mode" to 1, "mate" to 0), o, 0); f.act(0, play(card(1, 5))); f.act(1, play(card(1, 3))); assertEquals(2, f.legal(2).size)
    }

    @Test fun batakScore() {
        val one = listOf(listOf(card(0, 14)), listOf(card(1, 3)), listOf(card(2, 4)), listOf(card(2, 5)))
        val g = batak(mapOf("mode" to 0), one, 0); for (i in 0..3) assertNull(g.act(i, play(one[i][0]))); assertTrue(g.over)
        assertEquals(listOf(-50, -50, -50, -50), g.gains()); assertFalse(g.won(0))
        val z = batak(mapOf("mode" to 0, "zero" to 0), one, 0); for (i in 0..3) z.act(i, play(one[i][0])); assertEquals(listOf(-50, 0, 0, 0), z.gains())
    }

    @Test fun batakBidding() {
        val r = Rules(BatakKind, mapOf("mode" to 0)); val g = Batak(r, 4, Random(3), null, 0); fun bid(n: Int): Obj = mapOf("t" to "bid", "n" to n)
        assertEquals(1, g.cur); assertEquals("En az 5 söylemelisin", g.act(1, bid(4))); assertNull(g.act(1, bid(6))); assertEquals("En az 7 söylemelisin", g.act(2, bid(6))); g.act(2, bid(0)); g.act(3, bid(7)); g.act(0, bid(0)); assertEquals(1, g.cur); g.act(1, bid(0))
        assertEquals(3, g.bidder); assertEquals(Batak.Phase.KOZ, g.phase); assertNull(g.act(3, mapOf("t" to "trump", "s" to 2))); assertEquals(Batak.Phase.PLAY, g.phase)
        val p = Batak(r, 4, Random(3), null, 0); for (i in listOf(1, 2, 3, 0)) p.act(i, bid(0)); assertEquals(0, p.bidder); assertEquals(4, p.high)
    }

    private fun pis(m: Obj, hands: List<List<Int>>, top: Int, extra: Obj = emptyMap()) = Pis(Rules(PisKind, m), hands.size, Random(1), mapOf<String, Any?>("n" to hands.size, "hands" to hands, "cur" to 0, "draw" to (20..40).toList(), "pile" to listOf(top), "color" to suit(top), "dir" to 1, "drawn" to -1, "open" to -1, "winner" to -1) + extra)

    @Test fun pisSevens() {
        val g = pis(emptyMap(), listOf(listOf(card(1, 7), card(1, 3)), listOf(card(2, 7), card(3, 4)), listOf(card(3, 5), card(3, 6))), card(1, 2))
        assertNull(g.act(0, play(card(1, 7)))); assertEquals(3, g.pen); assertEquals(0, g.open)
        // Tek kartını söylemeyen yakalanır, ceza üst üste biner
        assertNull(g.act(1, mapOf("t" to "catch"))); assertEquals(3, g.hands[0].size)
        assertNull(g.act(1, play(card(2, 7)))); assertEquals(6, g.pen); assertNull(g.act(2, mapOf("t" to "draw"))); assertEquals(8, g.hands[2].size); assertEquals(0, g.cur)
    }

    @Test fun pisSpecials() {
        val h = listOf(listOf(card(1, 14), card(1, 11), card(1, 8), card(1, 10)), listOf(card(2, 9), card(2, 3)), listOf(card(3, 5), card(3, 6)))
        val g = pis(emptyMap(), h, card(1, 2)); g.act(0, play(card(1, 14))); assertEquals(0, g.cur); g.act(0, play(card(1, 8))); assertEquals(2, g.cur)
        val y = pis(emptyMap(), h, card(1, 2)); y.act(0, play(card(1, 10))); assertEquals(-1, y.dir); assertEquals(2, y.cur)
        val j = pis(emptyMap(), h, card(3, 2)); assertEquals("Renk seç", j.act(0, play(card(1, 11)))); assertNull(j.act(0, mapOf("t" to "play", "c" to card(1, 11), "s" to 2))); assertEquals(2, j.color); assertTrue(j.can(1, card(2, 9)))
        val b = pis(mapOf("call" to 0), listOf(listOf(card(1, 11)), listOf(card(2, 9), card(2, 13))), card(1, 2)); b.act(0, mapOf("t" to "play", "c" to card(1, 11), "s" to 0)); assertTrue(b.over); assertEquals(listOf(0, 38), b.gains())
    }

    /** Oyun sürerken kalkanın yerine robot, dönenin robotun yerine oturması; fazla gelenin beklemesi. */
    @Test fun leaveAndSit() {
        var t = 0L; val dir = File.createTempFile("kart", "").apply { delete(); mkdirs() }; val x = Table(BatakKind, dir, { t }, Random(4), false)
        class Phone(val dev: String) { var last: Obj = emptyMap(); val l = PartyLink(null) { val m = Json.obj(it); if (m.s("t") in listOf("view", "who")) last = m }; fun send(vararg m: Pair<String, Any?>) = x.handle(l, mapOf(*m)) }
        val a = Phone("a"); val b = Phone("b"); a.send("t" to "hello", "dev" to "a", "host" to true); a.send("t" to "join", "name" to "Can"); b.send("t" to "hello", "dev" to "b"); b.send("t" to "join", "name" to "Ece"); a.send("t" to "start")
        assertEquals(4, x.players.size); val ece = x.players.first { it.name == "Ece" }; val hand = x.game!!.hands[ece.at].toList(); ece.score = 30
        b.send("t" to "quit"); assertEquals("who", b.last.s("t")); val r = x.players.first { it.at == ece.at }; assertTrue(r.bot); assertEquals(30, r.score); assertEquals(hand, x.game!!.hands[ece.at].toList())
        a.send("t" to "quit"); assertTrue(x.players.any { it.name == "Can" })
        b.send("t" to "join", "name" to "Ece"); assertEquals(ece.at, x.players.first { it.name == "Ece" }.at); assertEquals(30, x.players.first { it.name == "Ece" }.score)
        for (n in 1..3) Phone("c$n").let { it.send("t" to "hello", "dev" to "c$n"); it.send("t" to "join", "name" to "Kişi $n") }
        val w = x.players.single { it.at < 0 }; a.send("t" to "sit", "id" to w.id); assertEquals(-1, w.at); a.send("t" to "kick", "id" to x.players.first { it.name == "Ece" }.id); a.send("t" to "sit", "id" to w.id); assertEquals(ece.at, w.at)
        assertEquals(4, x.players.count { it.at >= 0 }); assertTrue(a.last.objs("players").isNotEmpty()); x.close(); dir.deleteRecursively()
    }
}
