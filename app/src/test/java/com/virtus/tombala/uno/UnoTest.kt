package com.virtus.tombala.uno

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class UnoTest {
    private fun Engine.all() = hands.sumOf { it.size } + draw.size + piles.sumOf { it.cards.size }
    /** Rastgele ama geçerli bir hamle; arada saçma istekler de gönderilir. */
    private fun random(g: Engine, r: Random) {
        val i = g.waiting().random(r)
        if (r.nextInt(12) == 0) g.act(r.nextInt(g.n), mapOf("t" to listOf("play", "draw", "pass", "take", "doubt", "color", "give", "call", "catch").random(r), "card" to r.nextInt(g.cards.size), "c" to r.nextInt(5), "who" to r.nextInt(g.n), "flex" to r.nextBoolean(), "pile" to r.nextInt(3)))
        if (g.over || i !in g.waiting()) return
        for (j in 0 until g.n) if (g.active(j) && r.nextInt(3) == 0) g.hands[j].firstOrNull { g.canJump(j, it) }?.let { c -> assertNull(g.act(j, mapOf("t" to "play", "card" to c.id, "c" to 1, "who" to (0 until g.n).first { it != j && g.active(it) }))); return }
        if (r.nextInt(4) == 0) return g.auto(i)
        val m: Obj = when {
            g.give.isNotEmpty() -> mapOf("t" to "give", "card" to g.hands[i].random(r).id)
            g.ask > 0 -> mapOf("t" to "color", "c" to r.nextInt(4))
            g.doubt >= 0 && r.nextBoolean() -> mapOf("t" to "doubt")
            else -> { val o = g.options(i)
                if (o.isEmpty() || r.nextInt(8) == 0) (if (g.pen > 0 || g.penColor >= 0) mapOf("t" to "take") else if (g.canPass(i)) mapOf("t" to "pass") else if (g.canDraw(i)) mapOf("t" to "draw") else null) ?: return g.auto(i)
                else o.random(r).let { (c, x, p) -> mapOf("t" to "play", "card" to c.id, "flex" to x, "pile" to p, "c" to r.nextInt(4), "who" to (0 until g.n).filter { it != i && g.active(it) }.random(r)) } }
        }
        val e = g.act(i, m); assertNull("$m → $e", e)
    }

    @Test fun binlerceOyunSonunaKadarGider() {
        val counts = mapOf(Mode.KLASIK to 108, Mode.ACIMASIZ to 168, Mode.GUC to 104)
        for (mode in Mode.entries) { assertEquals(mode.name, counts[mode] ?: 112, deck(mode).size); var most = 0; var stuck = 0
            for (s in 0 until 260) {
                val r = Random(s * 31 + mode.ordinal); var rules = Rules(mapOf("mode" to mode.ordinal)); for (w in Rules.SWITCHES) rules = rules.with(mapOf(w.key to r.nextBoolean()))
                val n = if (mode == Mode.TAKIM) 4 + 2 * r.nextInt(4) else 2 + r.nextInt(mode.max - 1); var g = Engine(rules, n, r); var k = 0
                while (!g.over) {
                    val before = g.rev; random(g, r); assertEquals("$mode $s kart sayısı", g.cards.size, g.all()); assertTrue(g.waiting().isNotEmpty() || g.over)
                    if (k % 40 == 7) g = Engine(rules, n, r, Json.obj(Json.write(g.save())))
                    if (++k > 30_000) fail("$mode $s bitmedi: ${g.save()} $before")
                }
                most = maxOf(most, k); if (g.events.lastOrNull()?.b("stuck") == true) stuck++
                assertTrue(g.gained >= 0 && g.winner >= 0); if (mode == Mode.ACIMASIZ) assertTrue(g.hands.all { it.size < 25 + 25 })
            }
            println("$mode en uzun $most hamle, kartı biten $stuck") }
    }

    private fun engine(mode: Mode, n: Int, vararg on: String, hands: List<List<Face>>, top: Face): Engine {
        val g = Engine(Rules(mapOf("mode" to mode.ordinal) + Rules.SWITCHES.associate { it.key to (it.key in on) }), n, Random(3))
        val free = ArrayList(g.cards); fun take(f: Face) = free.first { it.a == f }.also { free -= it }
        g.hands.forEachIndexed { i, h -> h.clear(); h += hands[i].map(::take) }; val t = take(top); g.piles[0].let { it.cards.clear(); it.cards += t; it.face = top; it.color = top.c }; g.draw.clear(); g.draw += free.shuffled(Random(1)); return g
    }
    private fun N(c: Int, n: Int) = Face("n", c, n)
    private fun Engine.play(i: Int, k: Int, c: Int = 0, who: Int = -1) = act(i, mapOf("t" to "play", "card" to hands[i][k].id, "c" to c, "who" to who))
    private val filler = listOf(N(3, 1), N(3, 2), N(3, 3))

    @Test fun artiDortItirazi() {
        fun g(h: List<Face>) = engine(Mode.KLASIK, 3, hands = listOf(h, filler, filler), top = N(0, 5))
        g(listOf(Face("wd", -1, 4), N(0, 1), N(1, 1))).let { g -> assertNull(g.play(0, 0, 2)); assertEquals(0, g.doubt); assertNull(g.act(1, mapOf("t" to "doubt"))); assertEquals("haksız atan çeker", 6, g.hands[0].size); assertEquals(1, g.cur); assertEquals(3, g.hands[1].size); assertEquals(1, g.peek!!.first) }
        g(listOf(Face("wd", -1, 4), N(2, 1), N(1, 1))).let { g -> g.play(0, 0, 2); g.act(1, mapOf("t" to "doubt")); assertEquals("boşuna itiraz eden 6 çeker", 9, g.hands[1].size); assertEquals(2, g.cur) }
        g(listOf(Face("wd", -1, 4), N(2, 1), N(1, 1))).let { g -> g.play(0, 0, 2); g.act(1, mapOf("t" to "take")); assertEquals(7, g.hands[1].size); assertEquals(2, g.cur); assertEquals(2, g.piles[0].color) }
        g(listOf(Face("wd", -1, 4))).let { g -> g.play(0, 0, 2); assertTrue(g.over); assertEquals("son kart +4 ise önce çekilir", 7, g.hands[1].size) }
    }

    @Test fun tekKartUnutanYakalanir() {
        fun g() = engine(Mode.KLASIK, 3, hands = listOf(listOf(N(0, 1), N(1, 1)), filler, filler), top = N(0, 5))
        g().let { g -> g.play(0, 0); assertEquals(0, g.open); assertNull(g.act(2, mapOf("t" to "catch"))); assertEquals(3, g.hands[0].size) }
        g().let { g -> g.act(0, mapOf("t" to "call")); g.play(0, 0); assertEquals(-1, g.open); assertEquals("", g.act(2, mapOf("t" to "catch"))) }
        g().let { g -> g.play(0, 0); g.act(1, mapOf("t" to "draw")); assertEquals("sıradaki oynayınca geçer", -1, g.open) }
    }

    @Test fun cezaKatlanirParasutRengiAtarIkiKisideYonPastir() {
        engine(Mode.KLASIK, 3, "stack", hands = listOf(listOf(Face("d", 0, 2), N(1, 1)), listOf(Face("d", 1, 2), N(1, 2)), filler), top = N(0, 5)).let { g -> g.play(0, 0); assertEquals(1, g.cur); g.play(1, 0); assertEquals(7, g.hands[2].size); assertEquals(0, g.cur) }
        engine(Mode.ACIMASIZ, 3, hands = listOf(listOf(Face("p", 0), N(0, 1), Face("s", 0), N(2, 4), N(1, 1)), filler, filler), top = N(0, 5)).let { g -> g.play(0, 0); assertEquals(2, g.hands[0].size); assertEquals("p", g.piles[0].face.k); assertEquals(1, g.cur) }
        engine(Mode.KLASIK, 2, hands = listOf(listOf(Face("r", 0), N(1, 1), N(1, 2)), filler), top = N(0, 5)).let { g -> g.play(0, 0); assertEquals(0, g.cur) }
    }

    // Masa

    private var t = 0L
    private val dir = File.createTempFile("tvuno", "").let { it.delete(); it.mkdirs(); it }
    private class Screen { val got = ArrayList<Obj>(); val link = PartyLink(null) { got += Json.obj(it) }; val view get() = got.last { it.s("t") == "view" } }
    private fun Table.say(s: Screen, vararg m: Pair<String, Any?>) = handle(s.link, mapOf(*m))
    private fun Table.board() = Screen().also { say(it, "t" to "hello", "board" to true) }
    private fun Table.phone(dev: String, name: String? = null) = Screen().also { say(it, "t" to "hello", "dev" to dev); if (name != null) say(it, "t" to "join", "name" to name) }

    @Test fun elGizliKopanYerineOynanirVeMasaKayittanSurer() {
        for (mode in Mode.entries) {
            File(dir, "acik.txt").delete(); var z = Table(dir, { t }, Random(7 + mode.ordinal), false); val tv = z.board(); val l = listOf("Ayşe", "Can", "Ece", "Ali").mapIndexed { i, s -> z.phone("d$i", s) }
            z.say(tv, "t" to "rules", "v" to mapOf("mode" to mode.ordinal, "goal" to false)); z.say(tv, "t" to "start"); assertEquals(Step.PLAY, z.step)
            var k = 0
            while (z.step == Step.PLAY && k++ < 60) { t += 1000; z.tick(); val g = z.game!!; if (k % 3 == 0) g.waiting().firstOrNull()?.let { i -> val s = l[z.players.first { it.at == i }.id - 1]; if (s.view.o("my")?.b("draw") == true) z.say(s, "t" to "act", "a" to mapOf("t" to "draw")) }
                assertFalse("televizyona el gitti", Json.write(tv.view).contains("\"hand\"")); assertTrue(tv.got.none { it["hand"] != null || it["peek"] != null })
                l.forEachIndexed { i, s -> val v = s.view; val p = z.players.first { it.id == i + 1 }; if (v.i("me") != i + 1) fail("kimlik"); assertEquals(g.hands[p.at].map { it.id }, v.objs("hand").map { it.i("id") }); assertTrue(v.objs("players").all { it["hand"] == null }) } }
            if (z.step == Step.PLAY) { val eller = z.game!!.hands.map { h -> h.map { it.id } }; z.close(); z = Table(dir, { t }, Random(9), false); assertEquals(eller, z.game!!.hands.map { h -> h.map { it.id } })
                // Kimse yokken oyun bekler; tek telefon dönünce ötekilerin yerine oynanır ve oyun biter
                repeat(200) { t += 1000; z.tick() }; assertEquals(Step.PLAY, z.step); val tv2 = z.board(); z.phone("d0"); var n = 0; while (z.step == Step.PLAY && n++ < 60_000) { t += 1000; z.tick() }; assertEquals("$mode", Step.OVER, z.step); z.say(tv2, "t" to "again"); assertEquals(1, z.players.size) }
        }
    }

    @Test fun kayitliOyunSurdurulurVeSilinir() {
        val z = Table(dir, { t }, Random(1), false); val tv = z.board(); z.phone("a", "Ayşe"); z.phone("b", "Can"); z.say(tv, "t" to "start"); val id = z.id; val el = z.game!!.hands[0].map { it.id }
        z.say(tv, "t" to "park"); assertEquals(Step.LOBBY, z.step); assertEquals(id, tv.view.objs("saved")[0].s("id")); z.say(tv, "t" to "open", "id" to id); assertEquals(Step.PLAY, z.step); assertEquals(el, z.game!!.hands[0].map { it.id })
        z.say(tv, "t" to "park"); z.say(tv, "t" to "del", "id" to id); assertTrue(tv.view.objs("saved").isEmpty())
    }

    @Test fun cakisanSecenekler() {
        val r = Rules(mapOf("mode" to 0)).with(mapOf("cannon" to true)); assertTrue(r.cannon); assertTrue(r.with(mapOf("until" to true)).let { it.until && !it.cannon }); assertFalse(r.with(mapOf("mode" to Mode.JOKER.ordinal)).cannon)
        val a = Rules(mapOf("mode" to Mode.ACIMASIZ.ordinal)); assertTrue(a.stack && a.seven && a.until && a.goal == 1000); assertTrue(a.with(mapOf("cannon" to true)).let { it.cannon && !it.until }); assertTrue(a.with(mapOf("until" to false)).until)
    }

    /** Telefonun gördüğünden geçerli bir hamle çıkarır. */
    private fun answer(v: Obj, r: Random): Obj? {
        val my = v.o("my") ?: return null; if (!my.b("wait")) return null; val h = v.objs("hand"); val c = h.filter { it["can"] != null }
        return when { my.b("give") -> mapOf("t" to "give", "card" to h[0].i("id")); my.b("ask") -> mapOf("t" to "color", "c" to r.nextInt(4))
            c.isNotEmpty() -> c.random(r).let { x -> mapOf("t" to "play", "card" to x.i("id"), "pile" to x.ints("can")[0], "c" to r.nextInt(4), "who" to v.objs("players").first { it.i("id") != v.i("me") && it.i("at") >= 0 && !it.b("out") && it.i("cards") > 0 }.i("id")) }
            my.b("take") -> mapOf("t" to "take"); my.b("draw") -> mapOf("t" to "draw"); my.b("pass") -> mapOf("t" to "pass"); else -> null }
    }

    @Test fun tekBasinaBilgisayaraKarsi() {
        for (mode in Mode.entries) for (seed in 0 until 12) {
            val r = Random(seed * 13 + mode.ordinal); File(dir, "acik.txt").delete(); var z = Table(dir, { t }, r, false)
            val me = Screen(); z.say(me, "t" to "hello", "dev" to "ben", "host" to true); z.say(me, "t" to "join", "name" to "Can")
            z.say(me, "t" to "rules", "v" to Rules.SWITCHES.associate { it.key to (r.nextBoolean() && !(mode == Mode.TAKIM && it.key == "goal")) } + mapOf("mode" to mode.ordinal, "level" to seed % 3, "bots" to if (seed < 4) -1 else Rules.BOTS[2 + seed % 4]))
            assertNull(me.view["blocked"]); z.say(me, "t" to "start"); assertEquals("$mode", Step.PLAY, z.step); if (seed < 4) assertEquals(4, z.players.size)
            val n = z.players.size; var k = 0; var late: Screen? = null; var s = me
            while (z.step != Step.OVER && k++ < 300_000) {
                t += 300; z.tick(); if (z.step == Step.PLAY) answer(s.view, r)?.let { z.say(s, "t" to "act", "a" to it) }
                // Arada uygulama kapanıp açılır, bir arkadaş gelip bilgisayarın yerine oturur
                if (k == 200) { z.close(); z = Table(dir, { t }, r, false); s = Screen(); z.say(s, "t" to "hello", "dev" to "ben", "host" to true); assertEquals(n, z.players.size) }
                if (k == 400 && seed % 2 == 0) late = z.phone("ece", "Ece")
                if (k > 250_000) { z.say(s, "t" to "finish") }
            }
            assertTrue("$mode $seed bitmedi", k < 250_000); if (late != null && z.players.any { it.name == "Ece" && it.at >= 0 }) assertEquals("$mode", n, z.players.size)
            z.say(s, "t" to "again"); assertTrue(z.players.none { it.bot }); z.close()
        }
        // Kapalıysa eskisi gibi en az iki kişi gerekir
        File(dir, "acik.txt").delete(); val z = Table(dir, { t }, Random(1), false); val tv = z.board(); z.phone("a", "Ayşe"); z.say(tv, "t" to "rules", "v" to mapOf("mode" to 0, "bots" to 0)); assertEquals("En az 2 oyuncu gerekiyor", tv.view.s("blocked"))
        z.say(tv, "t" to "rules", "v" to mapOf("bots" to -1)); z.phone("b", "Can"); assertEquals(0, tv.view.i("bots")); z.say(tv, "t" to "start"); assertTrue("iki kişiye bilgisayar eklenmez", z.players.none { it.bot })
    }

    @Test fun bilgisayarinHamlesiHepGecerli() {
        for (mode in Mode.entries) for (s in 0 until 150) { val r = Random(s); var rules = Rules(mapOf("mode" to mode.ordinal)); for (w in Rules.SWITCHES) rules = rules.with(mapOf(w.key to r.nextBoolean())); val g = Engine(rules, 4, r, null, s % 4); var k = 0
            while (!g.over) { val i = g.waiting()[0]; val b = Brain(g, i, s % 3, r); if (i == g.cur && b.catches()) assertNull(g.act(i, mapOf("t" to "catch"))); if (g.over || i !in g.waiting()) continue; val m = b.move(); if (b.calls(m)) g.act(i, mapOf("t" to "call")); assertNull("$mode $m", g.act(i, m)); assertTrue("$mode $s bitmedi", ++k < 20_000) } }
    }
}
