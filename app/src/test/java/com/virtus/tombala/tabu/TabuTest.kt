package com.virtus.tombala.tabu

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class TabuTest {
    private val text = listOf(File("../kartlar/tabu.txt"), File("kartlar/tabu.txt")).first { it.isFile }.readText()
    private fun tmp() = File.createTempFile("tabu", "").let { it.delete(); it.mkdirs(); it }

    private class Rig(n: Int, val dir: File, text: String, seed: Int = 1) {
        var t = 0L; val table = Table(dir, Cards(dir, { text }), { t }, Random(seed), false)
        val got = HashMap<String, Obj>(); val links = HashMap<String, PartyLink>()
        init { on("tv", true); for (i in 1..n) { on("dev$i"); send("dev$i", "t" to "join", "name" to "K$i") } }
        fun on(d: String, board: Boolean = false) { val l = PartyLink(null) { s -> val m = Json.obj(s); if (m.s("t") == "view") got[d] = m }; links[d] = l; table.handle(l, mapOf("t" to "hello", "board" to board, "dev" to if (board) "" else d)) }
        fun off(d: String) { table.drop(links.remove(d)!!); got.remove(d) }
        fun send(d: String, vararg m: Pair<String, Any?>) = table.handle(links[d]!!, mapOf(*m))
        fun pass(ms: Long) { var k = ms; while (k > 0) { t += 500; k -= 500; table.tick() } }
        fun dev(id: Int) = table.players.first { it.id == id }.dev
        val teller get() = dev(table.teller)
        fun role(r: String) = table.players.filter { table.role(it) == r && links.containsKey(it.dev) }.map { it.dev }
        fun rules(vararg v: Pair<String, Any?>) = send("tv", "t" to "rules", "v" to mapOf(*v))
        /** Kart yalnız anlatanla denetleyende; televizyon ve tahmin eden açık kartın kelimesini hiçbir alanda görmez. */
        fun secret() { val c = table.card ?: return; for ((d, v) in got) { val p = table.players.firstOrNull { it.dev == d }; val r = p?.let { table.role(it) }; if (r == "tell" || r == "check") assertEquals(c.word, v.o("card")!!.s("w")) else { assertNull(v["card"]); assertFalse("$d kartı görüyor", Json.write(v).contains("\"w\":" + Json.write(c.word))) } } }
    }

    @Test fun kartDosyasiSaglam() {
        val lines = text.lines().filter { it.isNotBlank() && it[0] != '#' && it[0] != '[' }; val d = Deck.parse(text)!!
        assertEquals("okunamayan ya da yinelenen satır var", lines.size, d.cards.size); assertTrue(d.cards.size >= 200)
        for (c in d.cards) { assertTrue(c.word, c.ban.size in 5..7); assertFalse(c.word, c.ban.any { it.equals(c.word, true) }) }
        assertNull(Deck.parse("404: Not Found")); assertNull(Deck.parse(""))
    }

    @Test fun kartlarGuncellenir() {
        val dir = tmp(); var give: Cards.Fetched? = null; var tag: String? = "x"; val c = Cards(dir, { text }) { tag = it; give }
        assertNull(c.refresh()); assertNull(tag); val n = c.deck.cards.size
        give = Cards.Fetched("bozuk", "b"); assertNull(c.refresh()); assertEquals(n, c.deck.cards.size)
        give = Cards.Fetched("$text\n[Yeni konu]\n1 Deneme kartı: bir, iki, üç, dört\n", "e1"); assertEquals(1, c.refresh()); assertTrue("Yeni konu" in c.topics)
        val again = Cards(dir, { text }) { tag = it; null }; assertEquals(n + 1, again.deck.cards.size); again.refresh(); assertEquals("e1", tag)
        assertNull(again.add("Dedemin şapkası", "bir, iki, üç, dört")); assertNotNull(again.add("Dedemin şapkası", "bir, iki, üç, dört")); assertNotNull(again.add("Az", "bir, iki")); assertEquals(OWN, Cards(dir, { text }).topics.last())
    }

    @Test fun turAkisiPuanVeDuduk() {
        val r = Rig(4, tmp(), text); r.send("dev1", "t" to "start"); val t = r.table; assertEquals(Step.READY, t.step); assertNull(t.card)
        val a = r.teller; val mate = r.role("guess").single(); val (c1, c2) = r.role("check"); val me = t.sides[t.cur()]
        r.send(mate, "t" to "ready"); assertEquals(Step.READY, t.step); r.send(a, "t" to "ready"); assertEquals(Step.PLAY, t.step); r.secret()
        r.send(mate, "t" to "yes", "no" to 1); r.send(c1, "t" to "yes", "no" to 1); r.send(mate, "t" to "buzz", "no" to 1, "i" to 0); assertEquals(0, t.log.size)
        r.send(a, "t" to "yes", "no" to 1); assertEquals(1, me.score); r.secret()
        // İki rakip aynı anda basarsa tek ceza yazılır
        r.t += 5000; r.send(c1, "t" to "buzz", "no" to 2, "i" to 1); r.send(c2, "t" to "buzz", "no" to 2, "i" to 0); assertEquals(0, me.score); assertEquals(2, t.log.size)
        // "Bildi"den hemen sonra gelen düdük o kartı tabuya çevirir, geç kalan çeviremez
        r.send(a, "t" to "yes", "no" to 3); r.t += 1000; r.send(c1, "t" to "buzz", "no" to 3, "k" to "hand"); assertEquals(-1, me.score)
        r.send(c1, "t" to "undo", "no" to 3); assertEquals(0, me.score); r.send(a, "t" to "yes", "no" to 4); r.t += 4000; r.send(c1, "t" to "buzz", "no" to 4, "i" to 0); assertEquals(1, me.score)
        for (i in 5..7) r.send(a, "t" to "pass", "no" to i); r.send(a, "t" to "pass", "no" to 8); assertEquals(8, t.no); r.send(a, "t" to "oops", "no" to 8); assertEquals(0, me.score)
        r.pass(61_000); assertEquals(Step.SUM, t.step); assertEquals('u', t.log.last().r); r.send(c1, "t" to "undo", "no" to 2); assertEquals(1, me.score)
        r.pass(21_000); assertEquals(Step.READY, t.step); assertTrue(r.teller == c1 || r.teller == c2)
    }

    @Test fun kopanAnlatanVeKaldigiYer() {
        val dir = tmp(); val r = Rig(4, dir, text); r.send("tv", "t" to "start"); val t = r.table; val a = r.teller; val b = r.role("guess").single(); r.send(a, "t" to "ready"); r.pass(10_000); val w = t.left
        r.off(a); r.pass(14_000); assertEquals(w, t.left); assertEquals(Step.PLAY, t.step); r.on(a); r.pass(1000); assertEquals(Step.PLAY, t.step); assertEquals(a, r.teller); r.secret()
        r.send(a, "t" to "yes", "no" to t.no); r.off(a); r.pass(16_000); assertEquals(b, r.teller); assertEquals(Step.READY, t.step); val l = t.left; assertTrue(l < 50_000); r.send(b, "t" to "ready"); assertEquals(l, t.left); assertEquals(0, t.players.first { it.dev == b }.tells)
        // Uygulama kapanıp açılınca aynı kart, puan ve süre
        val word = t.card!!.word; val again = Rig(0, dir, text); assertEquals(Step.PLAY, again.table.step); assertEquals(word, again.table.card!!.word); assertEquals(1, again.table.sides.sumOf { it.score }); again.pass(5000); assertEquals(l, again.table.left)
        // Denetleyen kimse kalmazsa süre durur
        for (d in r.role("check")) r.off(d); r.pass(5000); assertEquals(l, t.left)
    }

    /** Rastgele oynanan oyunlar her ayarda biter, kart tekrar etmez, puan toplamı kayıtla tutar ve kelime sızmaz. */
    @Test fun rastgeleOyunlarBiter() {
        for (s in 0 until 160) {
            val x = Random(s); val teams = listOf(0, 2, 2, 3, 4)[s % 5]; val n = if (teams == 0) 3 else teams * 2 + x.nextInt(4); val r = Rig(n, tmp(), text, s); val t = r.table
            r.rules("teams" to teams); r.rules("mode" to s % 4); r.rules("goal" to listOf(1, 2, 30)[x.nextInt(3)], "rival" to x.nextBoolean(), "secs" to 30, "gold" to (s % 3 > 0)); r.send("tv", "t" to "shuffle"); r.send("tv", "t" to "start"); assertEquals("$s", Step.READY, t.step)
            var k = 0; var used = HashSet<String>()
            while (t.step != Step.OVER) {
                if (++k > 40_000) fail("$s bitmedi ${t.step}"); val dt = 500L + x.nextInt(2500)
                when (t.step) {
                    Step.READY -> r.send(r.teller, "t" to "ready"); Step.SUM -> if (x.nextBoolean()) r.send("tv", "t" to "next") else r.pass(20_500)
                    else -> { val c = t.card!!.key; if (x.nextInt(4) == 0) r.secret(); r.pass(dt); if (t.step == Step.PLAY) { val was = t.no
                        when (x.nextInt(9)) { 0, 1 -> r.send(r.role("check").random(x), "t" to "buzz", "no" to t.no, "i" to x.nextInt(4)); 2 -> r.send(r.teller, "t" to "pass", "no" to t.no); 3 -> t.log.lastOrNull { it.r == 't' }?.let { r.send(r.role("check").random(x), "t" to "undo", "no" to it.no) }; else -> r.send(r.teller, "t" to "yes", "no" to t.no) }
                        if (t.no != was) { if (used.size < 60) assertTrue("$s tekrar $c", used.add(c)) } } }
                }
            }
            val top = t.sides.maxOf { it.score }; if (t.rules.gold && t.golden < 5) assertEquals("$s beraberlik", 1, t.sides.count { it.score == top })
            r.send("tv", "t" to "again"); assertEquals(Step.LOBBY, t.step)
        }
    }
}
