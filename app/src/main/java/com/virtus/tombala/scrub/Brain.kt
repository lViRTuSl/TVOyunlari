package com.virtus.tombala.scrub

import kotlin.random.Random

/** Bulunan hamle: ana kelime, taşlar ve toplam puan. */
class Move(val word: String, val puts: List<Put>, val points: Int)

/**
 * Tahtaya uyan hamleleri bulur (Appel ve Jacobson'ın kelime ağı yöntemi). Yalnız o koltuğun bildiğini kullanır: kendi taşları ve tahta.
 * Kurulurken tahtanın kopyasını alır, uzun sürerse oyunun kilidini tutmadan çalışır.
 */
class Brain(g: Engine, private val rack: List<Int>, private val dict: Dawg, private val fits: (ByteArray) -> Boolean) {
    private val lang = g.lang; private val size = lang.letters.length; private val first = g.empty
    private val cell = IntArray(CELLS) { if (g.board[it] < 0) -1 else g.letter(g.board[it]) }
    private val worth = IntArray(CELLS) { if (g.board[it] < 0) 0 else g.value(g.board[it]) }
    private val gift = IntArray(CELLS) { g.gifts[it] ?: 0 }
    val moves = ArrayList<Move>()

    /** Bütün hamleler; [max] süre (ms) dolarsa eldekilerle yetinir. */
    fun find(max: Long = 4000): Brain { val end = System.nanoTime() + max * 1_000_000; for (d in intArrayOf(1, N)) for (line in 0 until N) { if (System.nanoTime() > end) return this; Line(d, line).run() }; return this }

    private inner class Line(val d: Int, val line: Int) {
        private val o = if (d == N) 1 else N
        private fun c(i: Int) = if (d == 1) line * N + i else i * N + line
        /** Dik yöndeki kelimeyi bozmayan harfler ve o kelimenin puanı; dik komşu yoksa -1. */
        private val mask = IntArray(N) { -1 }; private val side = IntArray(N) { -1 }; private val anchor = BooleanArray(N)
        private val left = IntArray(LETTERS); private val word = IntArray(N); private val used = IntArray(N) { -1 }

        fun run() {
            var any = false
            for (i in 0 until N) {
                val p = c(i); if (cell[p] >= 0) continue
                var a = p; while ((if (o == 1) a % N > 0 else a >= N) && cell[a - o] >= 0) a -= o; var b = p; while ((if (o == 1) b % N < N - 1 else b < CELLS - N) && cell[b + o] >= 0) b += o
                if (a != b) { val len = (b - a) / o + 1; val w = ByteArray(len); var s = 0; for (k in 0 until len) { val x = a + k * o; if (x != p) { w[k] = cell[x].toByte(); s += worth[x] } }; val at = (p - a) / o; var m = 0; for (l in 0 until size) { w[at] = l.toByte(); if (fits(w)) m = m or (1 shl l) }; mask[i] = m; side[i] = s }
                anchor[i] = if (first) p == CENTER else a != b || i > 0 && cell[c(i - 1)] >= 0 || i < N - 1 && cell[c(i + 1)] >= 0; any = any || anchor[i]
            }
            if (!any) return; for (t in rack) left[lang.tiles[t]]++
            // Her başlangıç hücresinden sağa: solunda taş olmayan her yer kelimenin başı olabilir, en az bir bağlantı hücresinden geçmesi gerekir
            for (i in 0 until N - 1) if (i == 0 || cell[c(i - 1)] < 0) { var j = i; var free = 0; while (j < N && !anchor[j]) { if (cell[c(j)] < 0) free++; j++ }; if (j < N && free < rack.size) go(i, i, dict.root, 0, 1, 0, 0, false, 0) }
        }

        private fun go(start: Int, i: Int, node: Int, sum: Int, mult: Int, cross: Int, n: Int, hook: Boolean, extra: Int) {
            if (i >= N || node == 0) return; val p = c(i)
            if (cell[p] >= 0) { val x = dict.edge(node, cell[p]); if (x == 0) return; word[i] = cell[p]; used[i] = -1; step(start, i, x, sum + worth[p], mult, cross, n, hook, extra); return }
            if (n == rack.size) return
            dict.each(node) { x -> val l = Dawg.letter(x); if (mask[i] and (1 shl l) != 0) { if (left[l] > 0) lay(start, i, x, l, l, p, sum, mult, cross, n, hook, extra); if (left[Lang.BLANK] > 0) lay(start, i, x, l, Lang.BLANK, p, sum, mult, cross, n, hook, extra) } }
        }
        private fun lay(start: Int, i: Int, x: Int, l: Int, tile: Int, p: Int, sum: Int, mult: Int, cross: Int, n: Int, hook: Boolean, extra: Int) {
            left[tile]--; word[i] = l; used[i] = tile; val v = if (tile == Lang.BLANK) 0 else lang.value[tile]; var a = v; var m = 1
            when (BONUS[p]) { 1 -> a = v * 2; 2 -> a = v * 3; 3 -> m = 2; 4 -> m = 3 }
            step(start, i, x, sum + a, mult * m, cross + if (side[i] >= 0) (side[i] + a) * m else 0, n + 1, hook || anchor[i], extra + gift[p]); left[tile]++; used[i] = tile
        }
        private fun step(start: Int, i: Int, x: Int, sum: Int, mult: Int, cross: Int, n: Int, hook: Boolean, extra: Int) {
            if (Dawg.end(x) && hook && n > 0 && i > start && (i == N - 1 || cell[c(i + 1)] < 0)) add(start, i, sum * mult + cross + extra + if (n == RACK) ALL_SEVEN else 0)
            go(start, i + 1, Dawg.child(x), sum, mult, cross, n, hook, extra)
        }
        private fun add(a: Int, b: Int, points: Int) {
            if (moves.size > 30_000) return
            val pool = ArrayList(rack); val puts = ArrayList<Put>(); for (i in a..b) if (cell[c(i)] < 0) { val k = pool.indexOfFirst { lang.tiles[it] == used[i] }; puts += Put(c(i), pool.removeAt(k), word[i]) }
            moves += Move(lang.text(ByteArray(b - a + 1) { word[a + it].toByte() }), puts, points)
        }
    }

    private companion object { const val LETTERS = 32 }
}

/** Rakibin seçimi. [level] 0 kolay, 1 orta, 2 zor. Kolay rakip orta puanlı kısa kelimelerle yetinir, zor olan elinde kalacak taşları da düşünür. */
fun choose(l: List<Move>, level: Int, g: Engine, rack: List<Int>, rnd: Random): Move? {
    if (l.isEmpty()) return null
    if (level == 0) { val goal = 7 + rnd.nextInt(10); return l.shuffled(rnd).take(400).minByOrNull { kotlin.math.abs(it.points - goal) * 2 + it.word.length } }
    if (level == 1) { val s = l.sortedByDescending { it.points }; return s[minOf(s.size - 1, (rnd.nextDouble() * rnd.nextDouble() * minOf(s.size, 60)).toInt())] }
    fun stay(m: Move): Double { val rest = rack - m.puts.map { it.tile }.toSet(); if (g.bag.isEmpty()) return rest.sumOf { -g.value(it) } * 1.0; val v = rest.count { !g.isBlank(it) && g.lang.letters[g.lang.tiles[it]] in "AEIİOÖUÜ" }; val c = rest.size - v
        return rest.count { g.isBlank(it) } * 18.0 - kotlin.math.abs(v - c) * 1.6 - (rest.size - rest.map { g.lang.tiles[it] }.toSet().size) * 1.8 }
    return l.maxByOrNull { it.points + stay(it) }
}
