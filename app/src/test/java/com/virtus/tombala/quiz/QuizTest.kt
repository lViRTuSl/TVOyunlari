package com.virtus.tombala.quiz

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class QuizTest {
    private var t = 0L
    private val dir = File.createTempFile("bilgi", "").let { it.delete(); it.mkdirs(); it }
    private val lines = (0 until 360).map { "${it % 6}\t${1 + it / 6 % 10}\t${it % 4}\tDeneme sorusu $it?\ta$it\tb$it\tc$it\td$it" }
    private class Screen { val got = ArrayList<Obj>(); val link = Quiz.Link(null) { got += Json.obj(it) }; val view get() = got.last { it.s("t") == "view" } }
    private fun quiz(seed: Int = 1) = Quiz(dir, { Bank.of(lines) }, { t }, Random(seed), clock = false)
    private fun Quiz.to(s: Step) { var n = 0; while (step != s) { t += 100; tick(); check(++n < 2000) } }
    private fun Quiz.say(s: Screen, vararg m: Pair<String, Any?>) = handle(s.link, mapOf(*m))
    private fun Quiz.board() = Screen().also { say(it, "t" to "hello", "board" to true) }
    private fun Quiz.phone(dev: String, name: String? = null) = Screen().also { say(it, "t" to "hello", "dev" to dev); if (name != null) say(it, "t" to "join", "name" to name) }

    @Test fun paketAciliyor() {
        val f = File("src/main/assets/bilgi/sorular.bin"); val b = Bank.open(f.readBytes())
        assertTrue(b.size > 14_000); assertEquals(b.size, b.counts.sum()); assertTrue(b.counts.all { it > 500 })
        val ids = HashSet<Int>()
        for (i in 0 until b.size) b[i].let { q -> ids += q.id; assertTrue(q.text.length in 5..190 && q.level in 1..12 && q.answer in 0..3 && q.choices.size == 4 && q.choices.all { it.isNotBlank() }) }
        assertTrue(b.size - ids.size < 5)
    }

    @Test fun birOyunBastanSona() {
        val z = quiz(); val tv = z.board(); val a = z.phone("a", "Ayşe"); val b = z.phone("b", "Can")
        z.say(tv, "t" to "set", "total" to 10); z.say(tv, "t" to "start"); var levels = listOf<Int>(); val texts = HashSet<String>()
        repeat(10) {
            z.to(Step.ASK); val q = z.q!!; levels = levels + q.level; assertTrue("tekrar soru", texts.add(q.text))
            assertNull("cevap erken gitti", a.view["a"]); assertEquals(4, a.view.l("c").size)
            t += 2000; z.tick(); z.say(a, "t" to "pick", "no" to z.no, "c" to q.answer); z.say(a, "t" to "pick", "no" to z.no, "c" to (q.answer + 1) % 4)
            t += 5000; repeat(5) { z.tick() }; z.say(b, "t" to "pick", "no" to z.no, "c" to if (it % 2 == 0) q.answer else (q.answer + 1) % 4)
            z.to(Step.SHOW); assertEquals(q.answer, b.view.i("a"))
        }
        z.to(Step.OVER); val l = tv.view.objs("players")
        assertEquals(listOf("Ayşe", "Can"), l.map { it.s("name") }); assertEquals(10, l[0].i("right")); assertEquals(5, l[1].i("right")); assertTrue(l[0].i("score") > 2 * l[1].i("score"))
        assertTrue("kolaydan zora: $levels", levels.take(3).max() < levels.takeLast(3).min())
    }

    @Test fun hizliBilenCokAlir() { assertEquals(1000, Quiz.points(0)); assertEquals(400, Quiz.points(20_000)); assertTrue(Quiz.points(3000) > Quiz.points(9000)) }

    @Test fun kopanAyniYereDonerVeOyunKayittanSurer() {
        var z = quiz(); val tv = z.board(); val a = z.phone("a", "Ayşe"); z.phone("b", "Can")
        z.say(tv, "t" to "start"); z.to(Step.ASK); z.say(a, "t" to "pick", "no" to 1, "c" to z.q!!.answer); z.to(Step.SHOW); val puan = z.players[0].score; assertTrue(puan > 0)
        z.drop(a.link); val geri = z.phone("a"); assertEquals(puan, geri.view.objs("players").first { it.i("id") == geri.view.i("me") }.i("score"))
        // Kimliğini kaybeden telefon, bağlı olmayan adı seçer; bağlı olanın yerine geçemez
        z.drop(geri.link); val yeni = z.phone("c"); assertEquals("who", yeni.got.last().s("t")); z.say(yeni, "t" to "claim", "id" to z.players[1].id); assertEquals("who", yeni.got.last().s("t")); z.say(yeni, "t" to "claim", "id" to z.players[0].id); assertEquals("view", yeni.got.last().s("t"))
        z.to(Step.ASK); val soru = z.q!!.text; z.close()
        z = quiz(2); assertEquals(Step.READY, z.step); assertEquals(soru, z.q!!.text); assertEquals(puan, z.players[0].score)
        // Ekran ya da telefon yokken süre işlemez
        t += 60_000; repeat(100) { t += 1000; z.tick() }; assertEquals(Step.READY, z.step)
        z.board(); z.phone("c"); z.to(Step.ASK); assertEquals(soru, z.q!!.text)
    }

    @Test fun hataliSoruPuaniGeriAlinirVeBirDahaGelmez() {
        val z = quiz(); val tv = z.board(); val a = z.phone("a", "Ayşe"); z.say(tv, "t" to "start"); z.to(Step.ASK)
        val x = z.q!!; z.say(a, "t" to "pick", "no" to 1, "c" to x.answer); z.to(Step.SHOW); assertTrue(z.players[0].score > 0)
        z.say(tv, "t" to "bad"); assertEquals(0, z.players[0].score); assertEquals(0, z.players[0].right); assertEquals(1, z.no); assertNotEquals(x.id, z.q!!.id)
        assertTrue(File(dir, "hatali.txt").readText().contains("${x.id}"))
        val b = Bank.of(lines); val seen = HashMap<Int, Int>(); repeat(400) { i -> val q = b.pick(x.topic, x.level, seen, setOf(x.id), Random(i))!!; assertNotEquals(x.id, q.id); seen[q.id] = i }
        assertEquals("önce bütün yeni sorular çıkar", 59, seen.size)
    }

    @Test fun konuSecimiVeYetki() {
        val z = quiz(); val tv = z.board(); z.phone("a", "Ayşe"); val b = z.phone("b", "ayşe"); assertEquals("ayşe 2", z.players[1].name)
        z.say(b, "t" to "start"); assertEquals(Step.LOBBY, z.step)
        for (k in 0..4) z.say(tv, "t" to "set", "topic" to k); z.say(tv, "t" to "set", "topic" to 5); assertEquals(setOf(5), z.topics)
        z.say(tv, "t" to "start"); repeat(5) { z.to(Step.ASK); assertEquals(5, z.q!!.topic); z.to(Step.SHOW) }
        z.say(tv, "t" to "finish"); assertEquals(Step.OVER, z.step); z.say(tv, "t" to "again"); assertEquals(Step.LOBBY, z.step); assertEquals(2, z.players.size)
    }
}
