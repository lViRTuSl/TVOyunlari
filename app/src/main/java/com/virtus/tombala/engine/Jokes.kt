package com.virtus.tombala.engine

import kotlin.random.Random

/** Şakacı modun konuştuğu anlar. [key]: satır adlarının ön eki. [gap]: önceki şakadan sonra en az kaç çekiliş geçmeli. */
enum class Moment(val key: String, val gap: Int = 0) {
    START("basla"), WAIT("bekle"), ONE("tek", 2), NEAR("yakin", 3), ALONE("yalniz", 5), LAST("geri", 8), MISS("bos", 6),
    CINKO1("birinci"), CINKO2("ikinci"), FULL("tombala"), BINGO("bingo"), RUNNER("sira"), SHARED("ortak"), END("bitti"), EXIT("cikis"),
}

/** [text] ekrana yazılır ({ad} yerine oyuncunun adı gelir), [id] seslendirme dosyasının adıdır. */
data class Joke(val id: String, val text: String, val spoken: String) {
    fun named(name: String?) = text.replace("{ad}", name ?: "")
}

/** Satırlar "ad⇥ekran⇥ses" biçimindedir; ses boşsa ekrandaki okunur. Bir oyunda hiçbir şaka yinelenmez. */
class Jokes(lines: String, private val random: Random) {
    val all: List<Joke> = lines.lines().filter { it.isNotBlank() }.map { l -> l.split("\t").let { Joke(it[0], it[1], it.getOrNull(2).orEmpty().ifBlank { it[1] }) } }
    private val used = HashSet<String>()
    /** Son oyunlarda söylenenler: yeni oyunda önce söylenmemiş olanlar gelir. */
    private val told = HashMap<String, Int>()
    private var turn = 0
    private var lastAt = -100
    private var misses = 0

    fun newGame(drawn: Int = 0) { used.clear(); lastAt = drawn - 100; misses = 0 }

    fun pick(m: Moment, mode: Mode, santa: Boolean, name: String?): Joke? {
        fun of(prefix: String) = all.filter { j ->
            j.id.startsWith(prefix) && j.id.removePrefix(prefix).all { it.isDigit() } && j.id !in used && (name != null || "{ad}" !in j.text) &&
                (mode == Mode.TOMBALA || listOf(j.text, j.spoken).none { "inko" in it || "ombala" in it || "OMBALA" in it })
        }
        val own = if (santa) of("noel_" + m.key) else emptyList()
        val list = own.ifEmpty { of(m.key) }
        val oldest = list.minOfOrNull { told[it.id] ?: 0 } ?: return null
        return list.filter { (told[it.id] ?: 0) == oldest }.random(random).also { used += it.id; told[it.id] = ++turn }
    }

    /** Ödülsüz bir çekilişten sonra söylenecek bir şey var mı? Oyuncu numarası şakanın kimin hakkında olduğudur. */
    fun after(before: Game, now: Game, hits: List<Int>): Pair<Moment, Int?>? {
        misses = if (hits.isEmpty()) misses + 1 else 0
        val since = now.drawnCount - lastAt
        val found = situations(before, now, hits).firstOrNull { since >= it.first.gap } ?: return null
        lastAt = now.drawnCount
        return found
    }

    private fun situations(before: Game, now: Game, hits: List<Int>): List<Pair<Moment, Int?>> {
        val out = ArrayList<Pair<Moment, Int?>>()
        val near = hits.filter { now.distance(it) == 1 && before.distance(it) != 1 }
        val full = if (now.mode == Mode.BINGO) near else near.filter { now.cards[it].missingTotal(now.drawn) == 1 }
        if (full.isNotEmpty()) out += Moment.ONE to full.random(random)
        else if (near.isNotEmpty()) out += Moment.NEAR to near.random(random)
        if (now.mode == Mode.TOMBALA && now.cards.size >= 3) {
            now.cards.indices.filter { now.cards[it].fullLines(now.drawn).isEmpty() }.singleOrNull()?.let { out += Moment.ALONE to it }
            val left = now.cards.map { it.missingTotal(now.drawn) }; val sorted = left.sortedDescending()
            if (now.drawnCount >= 40 && sorted[0] - sorted[1] >= 2) out += Moment.LAST to left.indexOf(sorted[0])
        }
        if (misses >= (if (now.cards.size <= 6) 3 else 1)) out += Moment.MISS to null
        return out
    }
}
