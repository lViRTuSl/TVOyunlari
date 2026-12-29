package com.virtus.tombala.poly

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Bir kişi, ötekiler bilgisayar: oyun baştan sona takılmadan yürür. */
class PolyBotTest {
    private var t = 0L
    private class Screen(val r: Room, val dev: String) { var v: Obj = emptyMap(); val c = Conn(null) { s -> Json.obj(s).let { if (it.s("t") == "view") v = it } }; fun say(vararg m: Pair<String, Any?>) = r.handle(c, mapOf(*m)) }
    private fun room(rules: Obj, bots: Int) = Room("TEK234", "x", "1111", "ben", { t }, {}).also { it.rules = Rules(rules); it.setBots(bots) }
    private fun join(r: Room, dev: String, name: String) = Screen(r, dev).also { r.door.admit(dev); it.say("t" to "hello", "role" to "play", "dev" to dev, "pin" to "1111"); it.say("t" to "join", "name" to name) }

    @Test fun tekKisiBilgisayarlaraKarsi() {
        var trades = 0; var counters = 0; var bids = 0; var builds = 0; var done = 0; var mins = 0L; var human = 0; val wins = IntArray(3); var asked = 0
        for (s in 0 until 48) {
            val x = Random(s); val rules = (if (s % 3 == 0) emptyMap<String, Any>() else RULES.filter { it.key !in listOf("minutes", "turnSec", "mMin", "mMax", "mStart") }.associate { q -> q.key to q.choices.random(x).first }) + mapOf("botLevel" to s % 3, "minutes" to 90)
            var r = room(rules, 1 + s % 5); var me = join(r, "ben", "Can"); assertTrue(me.v.b("boss")); assertEquals(2 + s % 5, r.seats.size); me.say("t" to "start"); assertNotNull(r.game)
            var idle = 0; var last = ""; var k = 0; var seq = 0
            while (!r.game!!.over && k++ < 80_000) {
                t += 500; r.tick(); val g = r.game!!; PolyFuzz.check(g); if (g.over) break; val id = me.v.i("me"); val b = Brain(g, id, 1, x)
                for (e in g.log) if (e.n > seq) { seq = e.n; when (e.type) { "trade" -> trades++; "bid" -> if (e.data.i("p") != id) bids++; "build" -> if (e.data.i("p") != id) builds++; "offer" -> if ("karşı" in e.text) counters++ else if (e.data.i("to") == id) asked++ } }
                // Kişi arada teklif verir, gelene cevap yazar, artırmaya bazen katılır
                if (x.nextInt(120) == 0 && !g.p(id).out) { val o = g.players.filter { it.id != id && !it.out }.random(x); me.say("t" to "act", "a" to "offer", "to" to o.id, "gc" to g.mk.amt(x.nextInt(300)), "gp" to if (x.nextInt(6) == 0) g.props(id).shuffled(x).take(1) else emptyList<Int>(), "wp" to g.props(o.id).shuffled(x).take(x.nextInt(2))) }
                g.offers.firstOrNull { it.to == id }?.let { o -> if (x.nextInt(8) == 0) me.say("t" to "act", "a" to if (b.accepts(o)) "accept" else "reject", "id" to o.id) }
                val au = g.auction; if (au != null && au.by != id && id !in au.passed && x.nextInt(6) == 0) { val v = b.bid(au); me.say("t" to "act", "a" to if (v > 0) "bid" else "pass", "v" to v) }
                if (g.waiting() == id && x.nextInt(4) == 0) { val m = b.move(); if (m == null) me.say("t" to "act", "a" to "broke") else me.say(*(listOf("t" to "act") + m.toList()).toTypedArray()) }
                val now = "${g.step}/${g.log.lastOrNull()?.n}/${g.auction?.high}/${g.auction?.passed}"; if (now == last) { if (++idle > 240) fail("$s takıldı: ${Json.write(g.save()).take(900)}") } else { idle = 0; last = now }
                // Oyun başka cihaza ya da yeniden açılan uygulamaya geçer
                if (k % 1500 == 0) { r = Room.load(Json.obj(Json.write(r.save())), { t }, {}); me = Screen(r, "ben"); me.say("t" to "hello", "role" to "play", "dev" to "ben", "pin" to "1111"); me.say("t" to "go"); assertEquals(1 + s % 5, r.seats.count { it.bot }) }
            }
            val g = r.game!!; if (g.over) done++; mins += k / 120; if (g.ranking.firstOrNull() == me.v.i("me")) human++ ; if (g.p(me.v.i("me")).out) wins[s % 3]++
            t += 100_000
        }
        println("biten $done/48, ort ${mins / 48} dk, takas $trades, kişiye teklif $asked, karşı teklif $counters, bilgisayar artırması $bids, bilgisayarın diktiği $builds, kişi kazandı $human, kişi battı ${wins.toList()}")
        assertEquals(48, done); assertTrue(trades > 5 && bids > 50 && builds > 50)
    }

    @Test fun guclerVeHamleler() {
        val w = IntArray(3); var n = 0; val turns = ArrayList<Int>()
        for (s in 0 until 240) { val r = Random(s); val g = Engine(Rules(), List(3) { Pl(it + 1, "O$it", it, it) }, Random(s + 1000)); g.begin(); var k = 0; val shut = HashSet<String>()
            while (!g.over && k++ < 6000) { val au = g.auction; val x = g.waiting(); fun lv(id: Int) = (id + s) % 3
                g.offers.toList().forEach { o -> if (g.auction == null) { if (Brain(g, o.to, lv(o.to), r).accepts(o)) g.act(o.to, mapOf("a" to "accept", "id" to o.id)); g.act(o.to, mapOf("a" to "reject", "id" to o.id)) } }; if (g.over) break
                if (x == null && au != null) { val f = g.players.filter { !it.out && it.id != au.by && it.id !in au.passed }.shuffled(r); val b = f.firstNotNullOfOrNull { q -> Brain(g, q.id, lv(q.id), r).bid(au).takeIf { it > 0 }?.let { q.id to it } }
                    if (b != null) assertNull(g.act(b.first, mapOf("a" to "bid", "v" to b.second))) else { f.forEach { if (g.auction === au) g.act(it.id, mapOf("a" to "pass")) }; if (g.auction === au) g.closeAuction() }; continue }
                val id = x ?: continue; val b = Brain(g, id, lv(id), r); if (g.waiting() != id) continue
                if (g.phase == Engine.Phase.END && r.nextInt(8) == 0) b.propose(shut)?.let { (q, o) -> shut += q; assertNull(g.act(id, o)) }
                if (g.waiting() != id) continue; val m = b.move(); if (m == null) g.auto(id) else { val e = g.act(id, m); assertNull("$m", e) } }
            if (g.over) { n++; w[(g.ranking[0] + s) % 3]++; turns += g.players.sumOf { it.lap } } }
        println("biten $n/240, kazanan kolay ${w[0]} orta ${w[1]} zor ${w[2]}, ortanca tur ${turns.sorted().getOrNull(turns.size / 2)}")
    }

    @Test fun kadroVeYetki() {
        val r = room(emptyMap(), 3); val a = join(r, "ali", "Ali"); assertTrue(a.v.b("boss")); val me = join(r, "ben", "Can"); assertTrue(me.v.b("boss"))
        a.say("t" to "bots", "n" to 0); assertEquals(3, r.seats.count { it.bot }); me.say("t" to "bots", "n" to 20); assertEquals(MAX_SEATS, r.seats.size)
        // Dolu kadroda yeni gelen bilgisayarın yerini alır
        join(r, "ece", "Ece"); assertEquals(5, r.seats.count { it.bot }); me.say("t" to "bots", "n" to 0); me.say("t" to "start", "bots" to 2); assertEquals(5, r.game!!.players.size)
        assertEquals(r.seats.size, r.seats.map { it.color }.toSet().size); assertEquals(r.seats.size, r.seats.map { it.name }.toSet().size)
    }
}
