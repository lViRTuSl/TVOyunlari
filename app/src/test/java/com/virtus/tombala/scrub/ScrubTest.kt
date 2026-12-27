package com.virtus.tombala.scrub

import com.virtus.tombala.poly.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ScrubTest {
    private val dir = File("src/main/assets/scrub").takeIf { it.isDirectory } ?: File("app/src/main/assets/scrub")
    private fun temp() = File.createTempFile("scrub", "").apply { delete(); mkdirs(); deleteOnExit() }
    private fun dict(l: Lang) = Dict(l, { File(dir, "${l.code}.$it").readBytes() }, Own(File(temp(), "bizim.txt")))
    private val tr by lazy { dict(Lang.TR) }; private val en by lazy { dict(Lang.EN) }
    private fun Dict.ok(w: String, s: Boolean = false) = lang.word(w)?.let { has(it, s) } ?: false

    @Test fun tiles() { for (l in listOf(Lang.TR, Lang.EN)) assertEquals(100, l.tiles.size); assertEquals("İĞDIR", Lang.TR.text(Lang.TR.word("iğdır")!!)); assertEquals("KAĞIT", Lang.TR.text(Lang.TR.word("kâğıt")!!)); assertNull(Lang.TR.word("taxi")); assertNull(Lang.EN.word("şu")) }
    @Test fun words() {
        for (w in "kitap köprü yıldız gelmek evli su ev çay kahve şemsiye jandarma".split(' ')) assertTrue(w, tr.ok(w)); for (w in "kitapp zzz evlerde xyz".split(' ')) assertFalse(w, tr.ok(w))
        for (w in "evlerde kitabı burnu saati başlıyor yapabiliriz akşamkiler evdeki ayakkabımı gözlükçüler rengi vaktim gidiyorum hakkı diyor".split(' ')) { assertTrue(w, tr.ok(w, true)); assertFalse(w, tr.ok(w)) }
        for (w in "kitapı evlarda kapıa başlayor".split(' ')) assertFalse(w, tr.ok(w, true))
        for (w in "journey bridge playing qi zoo".split(' ')) assertTrue(w, en.ok(w)); assertFalse(en.ok("jurney"))
        val c = en.card("JOURNEY")!!; assertEquals("yolculuk", c.mean); assertEquals(2, c.level); assertEquals("GO", en.card("WENT")!!.base); assertTrue(tr.card("KÖPRÜ")!!.mean.isNotEmpty()); assertNull(en.card("ZZZ"))
        val (a, b) = patch(Lang.TR, "# açıklama\nzıpırdak\n-kitap\n"); assertEquals(setOf("ZIPIRDAK"), a); assertEquals(setOf("KİTAP"), b)
    }
    /** İlk kelime ortadan geçer, çarpanlar yalnız yeni taşa sayılır, dik kelimeler de puan getirir. */
    @Test fun scoring() {
        val g = Engine(Lang.EN, Rules(tr = false), 2, Random(1), null, 0, { true }); fun rack(p: Int, s: String): List<Int> { g.racks[p].clear(); val used = g.board.filter { it >= 0 }.toMutableSet(); return s.map { c -> val l = if (c == '?') Lang.BLANK else c - 'A'; Lang.EN.tiles.indices.first { Lang.EN.tiles[it] == l && used.add(it) } }.also { g.racks[p] += it } }
        val h = rack(0, "HORNXYZ")
        fun put(r: Int, c: Int, d: Int, l: List<Int>) = l.mapIndexed { i, t -> Put(r * N + c + i * d, t, Lang.EN.tiles[t]) }
        assertNotNull(g.look(0, put(0, 0, 1, h.take(4))).err); assertNotNull(g.look(0, listOf(Put(112, h[0], 7), Put(114, h[1], 14))).err)
        assertEquals(14, g.look(0, put(7, 5, 1, h.take(4))).points); assertNull(g.play(0, put(7, 5, 1, h.take(4)))); assertEquals(14, g.score[0]); assertEquals(1, g.cur)
        val k = rack(1, "FARMQVW"); val x = g.look(1, k.take(4).mapIndexed { i, t -> Put((5 + (if (i > 1) i + 1 else i)) * N + 7, t, Lang.EN.tiles[t]) }); assertTrue("${x.err} ${x.words.map { it.text }}", x.err == null); assertEquals(listOf("FARRM"), x.words.map { it.text })
        val q = rack(1, "?S"); val y = g.look(1, listOf(Put(7 * N + 9, q[0], 18))); assertEquals("HORNS", y.words[0].text); assertEquals(7, y.points)
    }
    /** Rakipler her ayarla baştan sona oynar: taş kaybolmaz, her kelime sözlükte vardır, rakibin puan hesabı kurallarla aynıdır, kayıttan aynı sürer. */
    @Test fun plays() {
        val rnd = Random(5); var moves = 0; val t0 = System.nanoTime(); var slow = 0L
        for (r in 0 until 14) { val d = if (r % 2 == 0) tr else en; val lv = r % 3; val rules = Rules(mapOf("gift" to (r % 4 == 1), "suffix" to (r == 6), "length" to if (r < 4) 0 else 2), d.lang.tr); val n = 2 + r % 3; val known = { w: ByteArray -> d.has(w, rules["suffix"]) }; var g = Engine(d.lang, rules, n, rnd, null, 0, known); val total = g.bag.size + n * RACK; var c = 0
            while (!g.over) { val p = g.cur; val a = System.nanoTime(); val l = Brain(g, g.racks[p].toList(), if (lv == 2) d.full else d.easy, known).find().moves; slow = maxOf(slow, System.nanoTime() - a); val m = choose(l, lv, g, g.racks[p], rnd)
                if (m == null) { if (g.bag.size >= RACK) assertNull(g.swap(p, g.racks[p].take(3))) else assertNull(g.pass(p)) } else { for (q in l.shuffled(rnd).take(12)) { val k = g.look(p, q.puts); assertNull(k.err); assertTrue(k.words.joinToString { it.text }, g.unknown(k).isEmpty()); assertEquals(q.word, q.points, k.points + q.puts.sumOf { g.gifts[it.cell] ?: 0 }) }; assertNull(g.play(p, m.puts)); moves++ }
                assertEquals(total, g.bag.size + g.racks.sumOf { it.size } + g.board.count { it >= 0 }); assertTrue(++c < 400)
                if (c % 9 == 0) { val s = Json.write(g.save()); g = Engine(d.lang, rules, n, rnd, Json.obj(s), 0, known); assertEquals(s, Json.write(g.save())) } }
        }
        println("$moves hamle, ${(System.nanoTime() - t0) / 1_000_000} ms, en uzun arama ${slow / 1_000_000} ms"); assertTrue(moves > 150)
    }
    private class Phone(val t: Table, val dev: String, val board: Boolean = false) { val got = ArrayList<Obj>(); val l = PartyLink(null) { synchronized(got) { got += Json.obj(it) } }; init { say("hello", "board" to board, "dev" to dev) }
        fun say(t: String, vararg p: Pair<String, Any?>) { this.t.handle(l, mapOf("t" to t, *p)) }; val v get() = synchronized(got) { got.last { it.s("t") == "view" } } }
    /** Masa: katılma, takımlar, ipucu, oylama, itiraz, mini test, kelime defteri ve kayıttan dönüş. */
    @Test fun table() {
        var now = 0L; val f = temp(); val own = Own(File(f, "bizim.txt"))
        fun make(r: Int) = Table(f, en, own, { now }, Random(r), false)
        var t = make(3)
        val tv = Phone(t, "tv", true); val a = Phone(t, "aaaaaaaaaaaaaaaa"); a.say("join", "name" to "Ayşe", "level" to 0); val b = Phone(t, "bbbbbbbbbbbbbbbb"); b.say("join", "name" to "Can", "level" to 2)
        tv.say("rules", "v" to mapOf("limit" to 60, "help" to false)); tv.say("start"); assertEquals("PLAY", tv.v.s("step")); assertEquals(2, tv.v.o("g")!!.i("n")); assertNull(tv.v["hand"]); fun run(ms: Long, until: () -> Boolean = { false }) { var k = 0L; while (k < ms && !until()) { now += 100; k += 100; t.tick(); Thread.sleep(1) } }
        fun turn() = if (a.v.b("turn")) a else b
        val p = turn(); p.say("act", "a" to mapOf("t" to "hint")); var i = 0; while (p.v.o("tip") == null && i++ < 300) Thread.sleep(10); assertEquals(1, p.v.o("tip")!!.i("step")); assertNull(p.v.o("tip")!!["w"]); assertEquals(2, p.v.i("debt"))
        repeat(2) { p.say("act", "a" to mapOf("t" to "hint")) }; val tip = p.v.o("tip")!!; assertEquals(10, p.v.i("debt")); p.say("dr", "k" to 4, "p" to tip.ints("p")); assertEquals(4, p.got.last { it.s("t") == "pv" }.i("k")); assertNotNull(tv.got.lastOrNull { it.s("t") == "dr" }); p.say("act", "a" to mapOf("t" to "play", "p" to tip.ints("p"))); assertFalse(p.v.b("turn")); assertEquals(tip.s("w"), tv.v.o("g")!!.o("last")!!.l("w")[0])
        // Sözlükte olmayan kelime: masaya sorulur, kabul edilince sözlüğe girer
        val q = turn(); val o = if (q === a) b else a; val g = t.game!!; val at = q.v.i("at"); val c0 = (0 until CELLS).filter { g.board[it] >= 0 }.minOrNull()!!; val h = g.racks[at].filter { !g.isBlank(it) }; val put = listOf(c0 - N, h[0], 0); val k = g.look(at, listOf(Put(put[0], put[1], Lang.EN.tiles[put[1]])))
        if (k.err == null && g.unknown(k).isNotEmpty()) { q.say("act", "a" to mapOf("t" to "play", "p" to put)); assertEquals("err", q.got.last { it.s("t") != "view" }.s("t")); q.say("act", "a" to mapOf("t" to "ask", "p" to put)); assertNotNull(o.v.o("vote")); o.say("act", "a" to mapOf("t" to "vote", "yes" to true)); assertNull(o.v.o("vote")); assertTrue(own.all.isNotEmpty()); assertTrue(g.board[put[0]] >= 0) }
        run(63_000) { tv.v.o("g")!!.l("ev").any { (it as Map<*, *>)["k"] == "pass" } }; assertTrue(tv.v.o("g")!!.l("ev").any { (it as Map<*, *>)["k"] == "pass" })
        // Televizyon kapanır, açılınca aynı yerden sürer; kopan oyuncunun yerine rakip oynar
        val rev = t.game!!.rev; t.close(); t = make(4); assertEquals(rev, t.game!!.rev); val tv2 = Phone(t, "tv", true); val a2 = Phone(t, "aaaaaaaaaaaaaaaa"); assertEquals("PLAY", a2.v.s("step"))
        var guard = 0; while (t.step == Step.PLAY && guard++ < 200) { if (a2.v.b("turn")) { if (t.game!!.history.size < 9) { a2.say("act", "a" to mapOf("t" to "hint")); var z = 0; while (a2.v.o("tip") == null && a2.v.b("turn") && z++ < 200) Thread.sleep(5); repeat(2) { a2.say("act", "a" to mapOf("t" to "hint")) }; val w = a2.v.o("tip")?.ints("p"); if (w != null) a2.say("act", "a" to mapOf("t" to "play", "p" to w)) else a2.say("act", "a" to mapOf("t" to "pass")) } else tv2.say("finish") } else run(18_000) { a2.v.b("turn") || t.step != Step.PLAY } }
        assertEquals(Step.QUIZ, t.step); var n = 0; while (a2.v.o("exam")!!.o("q") != null) { val x = a2.v.o("exam")!!; assertNull(x.o("q")!!["right"]); a2.say("ans", "i" to x.i("i"), "v" to 0); n++ }; assertTrue(n >= 3); run(3000); assertEquals(Step.OVER, t.step); val e = a2.v.o("graded")!!; assertEquals(n - e.i("good"), a2.v.o("book")!!.l("miss").size); assertEquals(5 * e.i("good"), tv2.v.o("g")!!.objs("seats")[a2.v.i("at")].i("gain")); assertTrue(tv2.v.o("sum")!!.l("words").isNotEmpty())
        tv2.say("again"); assertEquals(Step.LOBBY, t.step); t.close()
    }
    /** İtirazlı oyun: uydurma kelime geri alınır, boşa itiraz 10 puan götürür. Beş kişi takım olur. */
    @Test fun dispute() {
        var now = 0L; val t = Table(temp(), tr, Own(File(temp(), "b.txt")), { now }, Random(2), false); val tv = Phone(t, "tv", true); val l = (0 until 5).map { Phone(t, "$it".repeat(16)).also { p -> p.say("join", "name" to "Oyuncu $it") } }
        tv.say("rules", "v" to mapOf("preset" to 2)); tv.say("start"); assertTrue(tv.v.b("teams")); assertEquals(4, tv.v.o("g")!!.i("n")); assertEquals(l[0].v.l("hand"), l[4].v.l("hand"))
        val g = t.game!!; fun at() = l.first { it.v.i("at") == g.cur }
        val p = at(); val r = g.racks[g.cur].filter { !g.isBlank(it) }.take(5); val x = r.flatMapIndexed { i, tile -> listOf(CENTER - 2 + i, tile, 0) }; val seat = g.cur; p.say("act", "a" to mapOf("t" to "play", "p" to x)); assertNotNull(tv.v.o("check")); val other = l.first { it.v.i("at") != seat }; val bad = !tr.ok(g.pending!!.words[0]); other.say("act", "a" to mapOf("t" to "dispute")); assertNull(tv.v.o("check"))
        if (bad) { assertEquals(0, g.score[seat]); assertTrue(g.empty); assertEquals(7, g.racks[seat].size) } else assertEquals(-10, g.score[other.v.i("at")])
        while (g.cur != seat) { at().say("act", "a" to mapOf("t" to "pass")) }; val m = Brain(g, g.racks[seat].toList(), tr.easy) { w -> tr.has(w, false) }.find().moves.maxByOrNull { it.points }!!; p.say("act", "a" to mapOf("t" to "play", "p" to m.puts.flatMap { listOf(it.cell, it.tile, it.letter) })); other.say("act", "a" to mapOf("t" to "dispute")); assertEquals(m.points, g.score[seat]); assertTrue(g.score[other.v.i("at")] < 0); t.close()
    }
}
