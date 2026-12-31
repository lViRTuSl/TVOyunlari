package com.virtus.tombala.kart

import com.virtus.tombala.poly.*
import kotlin.random.Random

/** Batak ve türleri. */
object BatakKind : Kind("batak", listOf(
    Mode("İhaleli", "4 kişi, herkes tek. En çok el söyleyen kozu seçer", 4, 4),
    Mode("Eşli", "Karşılıklı ortaklar, ihale takımca tutulur", 4, 4, teams = true),
    Mode("Koz Maça", "İhale yok, herkes alacağı eli söyler", 4, 4),
    Mode("Gömmeli 3 kişi", "16'şar kart, 4 kart gömülür", 3, 3),
    Mode("Gömmeli 4 kişi", "12'şer kart, 4 kart gömülür", 4, 4),
    Mode("Eşli gömmeli", "Ortaklı, 4 kart gömülür", 4, 4, teams = true),
    Mode("3-5-8", "3 kişi. Dağıtan 8, sonraki 5, öteki 3 el almalı", 3, 3),
), listOf(
    Opt("hands", "Oyun kaç el sürsün?", "", 5, listOf(1, 3, 5, 7, 11, 21), listOf("Tek", "3", "5", "7", "11", "21")),
    Opt("min", "En az ihale", "", 0, listOf(0, 4, 5, 6, 7, 8), listOf("Türe göre", "4", "5", "6", "7", "8"), setOf(0, 1, 3, 4, 5)),
    Opt("pass", "Herkes pas derse", "", 0, listOf(0, 1), listOf("Dağıtan alır", "Yeniden dağıt"), setOf(0, 1, 3, 4, 5)),
    Opt("score", "Tutan ihale", "", 0, listOf(0, 1), listOf("Her el 10", "İhale × 10, fazlası 1"), setOf(0, 1, 3, 4, 5)),
    Opt("raise", "Büyütme zorunlu", "Yerdeki kartı geçebiliyorsan geçmek zorundasın.", 1),
    Opt("ruff", "Koz atma zorunlu", "İstenen renk elinde yoksa koz atarsın.", 1),
    Opt("open", "Koz çıkmadan açılmaz", "Yere koz düşmeden kozla el başlatılmaz.", 1),
    Opt("mate", "Ortak alırken serbest", "Eli ortağın alıyorsa büyütmek ya da koz atmak zorunda değilsin.", 1, only = setOf(1, 5)),
    Opt("zero", "Hiç el alamayan batar", "İhaleyi almayan da sıfır çekerse ihale kadar eksi yazar.", 1, only = setOf(0, 3, 4)),
    Opt("hint", "Yardımcı", "Öner düğmesi hangi kartın iyi olduğunu söyler.", 1),
    Opt("joke", "Şakacı mod", "Önemli anlarda ekrana kısa espriler yazılır.", 1),
)) {
    override fun deal(r: Rules, n: Int, rnd: Random, dealer: Int) = Batak(r, n, rnd, null, dealer)
    override fun load(r: Rules, m: Obj, rnd: Random) = Batak(r, m.i("n"), rnd, m)
    override fun show(e: Obj) = when (e.s("k")) { "deal" -> 1500L; "bid" -> 500L; "won" -> 1300L; "kitty" -> 1000L; "trump" -> 1200L; "play" -> 480L; "take" -> 1250L; "again" -> 1200L; else -> 0L }
}

class Batak(r: Rules, n: Int, rnd: Random, m: Obj? = null, dealer0: Int = 0) : Engine(r, n, rnd) {
    /** BID ihale, SAY koz maçada söz, KOZ koz seçimi (gömmelide önce [bury]), PLAY oyun. */
    enum class Phase { BID, SAY, BURY, KOZ, PLAY }
    val mode get() = r.mode
    val teams get() = r.info.teams
    private val kitty get() = mode >= 3
    var phase = Phase.BID; private set
    var dealer = dealer0; private set
    /** Söylenen el; -1 henüz konuşmadı, 0 pas. 3-5-8'de hedef. */
    val bids = IntArray(n) { -1 }
    var bidder = -1; private set
    var high = 0; private set
    var trump = -1; private set
    var opened = false; private set
    val took = IntArray(n)
    /** Yerdeki kartlar, atılış sırasıyla: oyuncu ve kart. */
    val trick = ArrayList<Pair<Int, Int>>()
    val seen = HashSet<Int>()
    private val pot = ArrayList<Int>()
    /** Oyuncuda bittiği görülen renkler. */
    private val out = List(n) { BooleanArray(4) }
    var last: List<Pair<Int, Int>> = emptyList(); private set
    private val size get() = if (mode == 3 || mode == 6) 16 else if (kitty) 12 else 13
    val least get() = if (r["min"] > 0) r["min"] else when (mode) { 1, 3, 5 -> 7; else -> 5 }

    init { if (m == null) deal() else { base(m); phase = Phase.valueOf(m.s("phase")); dealer = m.i("dealer"); bidder = m.i("bidder"); high = m.i("high"); trump = m.i("trump"); opened = m.b("opened"); m.ints("bids").forEachIndexed { i, x -> bids[i] = x }; m.ints("took").forEachIndexed { i, x -> took[i] = x }
        trick += m.ints("trick").chunked(2).map { it[0] to it[1] }; last = m.ints("last").chunked(2).map { it[0] to it[1] }; seen += m.ints("seen"); pot += m.ints("pot"); m.ints("out").forEach { out[it / 4][it % 4] = true } } }
    override fun extra(): Obj = mapOf("phase" to phase.name, "dealer" to dealer, "bidder" to bidder, "high" to high, "trump" to trump, "opened" to opened, "bids" to bids, "took" to took, "trick" to trick.flatMap { listOf(it.first, it.second) }, "last" to last.flatMap { listOf(it.first, it.second) }, "seen" to seen.toList(), "pot" to pot, "out" to (0 until n * 4).filter { out[it / 4][it % 4] })

    private fun deal() {
        val d = (0 until 52).shuffled(rnd); hands.forEachIndexed { i, h -> h.clear(); h += d.subList(i * size, (i + 1) * size) }; pot.clear(); pot += d.drop(n * size)
        bids.fill(-1); high = 0; bidder = -1; ev("deal", "p" to dealer); cur = (dealer + 1) % n
        phase = if (mode == 2) Phase.SAY else Phase.BID
        if (mode == 2) trump = 0
        if (mode == 6) { bids[dealer] = 8; bids[(dealer + 1) % n] = 5; bids[(dealer + 2) % n] = 3; bidder = dealer; high = 8; cur = dealer; pick() }
        rev++
    }

    override fun team(i: Int) = if (teams) i % 2 else i
    /** Gömü elde açılır ya da doğrudan koz seçilir. */
    private fun pick() { if (kitty) { hands[bidder] += pot; ev("kitty", "p" to bidder); phase = Phase.BURY } else phase = Phase.KOZ }

    override fun act(i: Int, m: Obj): String? {
        if (over || i != cur) return ""
        when (m.s("t")) {
            "bid" -> { val x = m.i("n")
                if (phase == Phase.SAY) { if (x !in 1..size) return ""; bids[i] = x; ev("bid", "p" to i, "n" to x); cur = (i + 1) % n; if (bids.all { it > 0 }) { phase = Phase.PLAY; bidder = cur } }
                else if (phase == Phase.BID) { if (x != 0 && x !in maxOf(least, high + 1)..size) return "En az ${maxOf(least, high + 1)} söylemelisin"; bids[i] = x; ev("bid", "p" to i, "n" to x); if (x > 0) { high = x; bidder = i }; turn() }
                else return "" }
            "bury" -> { if (phase != Phase.BURY) return ""; val l = m.ints("l").distinct(); if (l.size != 4 || l.any { it !in hands[i] }) return "Gömülecek 4 kart seç"; hands[i] -= l.toSet(); pot.clear(); pot += l; ev("bury", "p" to i); phase = Phase.KOZ }
            "trump" -> { val s = m.i("s", -1); if (phase != Phase.KOZ || s !in 0..3) return ""; trump = s; ev("trump", "p" to i, "s" to s); phase = Phase.PLAY }
            "play" -> { val c = m.i("c", -1); if (phase != Phase.PLAY || c !in hands[i]) return ""; if (c !in legal(i)) return why(i, c); play(i, c) }
            else -> return ""
        }
        rev++; return null
    }

    /** İhalede sıra pas demeyenler arasında döner. */
    private fun turn() {
        val active = (0 until n).filter { bids[it] != 0 }
        if (active.isEmpty()) { if (r["pass"] == 1) { ev("again"); dealer = (dealer + 1) % n; return deal() }; bidder = dealer; high = (least - 1).coerceAtLeast(1); return closed() }
        if (bidder >= 0 && (high == size || active.size == 1 && active[0] == bidder)) return closed()
        do cur = (cur + 1) % n while (bids[cur] == 0)
        if (cur == bidder) closed()
    }
    private fun closed() { bids.indices.forEach { bids[it] = if (it == bidder) high else 0 }; cur = bidder; ev("won", "p" to bidder, "n" to high); pick() }

    // Oyun

    private fun beats(a: Int, b: Int) = if (suit(a) == suit(b)) rank(a) > rank(b) else suit(a) == trump
    /** Şu an eli alan. */
    fun best(): Pair<Int, Int>? = trick.reduceOrNull { x, y -> if (beats(y.second, x.second)) y else x }

    fun legal(i: Int): List<Int> {
        val h = hands[i]; if (trick.isEmpty()) { val x = if (r.on("open") && !opened) h.filter { suit(it) != trump } else h; return x.ifEmpty { h } }
        val lead = suit(trick[0].second); val top = best()!!; val free = teams && r.on("mate") && top.first != i && team(top.first) == team(i)
        val same = h.filter { suit(it) == lead }
        if (same.isNotEmpty()) { if (free || !r.on("raise") || suit(top.second) != lead) return same; return same.filter { rank(it) > rank(top.second) }.ifEmpty { same } }
        val t = h.filter { suit(it) == trump }; if (t.isEmpty() || free || !r.on("ruff")) return h
        if (suit(top.second) == trump && r.on("raise")) return t.filter { rank(it) > rank(top.second) }.ifEmpty { t }
        return t
    }
    private fun why(i: Int, c: Int): String {
        if (trick.isEmpty()) return "Koz daha çıkmadı, başka renkle aç"
        val lead = suit(trick[0].second); if (hands[i].any { suit(it) == lead }) return if (suit(c) != lead) "${cap(SUITS[lead])} atmalısın" else "Elinde büyüğü var, büyütmelisin"
        return if (suit(c) != trump) "${cap(SUITS[lead])} yok, koz atmalısın" else "Daha büyük kozun var, onu atmalısın"
    }
    private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

    private fun play(i: Int, c: Int) {
        hands[i] -= c; seen += c; if (trick.isNotEmpty() && suit(c) != suit(trick[0].second)) out[i][suit(trick[0].second)] = true
        if (suit(c) == trump) opened = true
        trick += i to c; ev("play", "p" to i, "c" to c, "cut" to (trick.size > 1 && suit(c) == trump && suit(trick[0].second) != trump))
        if (trick.size < n) { cur = (i + 1) % n; return }
        val w = best()!!; took[w.first]++; last = trick.toList(); trick.clear(); cur = w.first; ev("take", "p" to w.first, "c" to w.second, "n" to took[w.first])
        if (hands.all { it.isEmpty() }) { over = true; ev("over", "p" to bidder, "ok" to if (mode == 2 || mode == 6) null else made(bidder)) }
    }

    /** Takımın ya da oyuncunun aldığı el. */
    fun sum(i: Int) = if (teams) (0 until n).filter { team(it) == team(i) }.sumOf { took[it] } else took[i]
    fun made(i: Int) = sum(i) >= if (mode == 2 || mode == 6) bids[i] else high
    override fun gains(): List<Int> = (0 until n).map { i -> val t = sum(i)
        when { mode == 2 -> if (made(i)) bids[i] * 10 + t - bids[i] else -bids[i] * 10
            mode == 6 -> (t - bids[i]) * 10
            team(i) == team(bidder) -> if (t < high) -high * 10 else if (r["score"] == 1) high * 10 + t - high else t * 10
            t == 0 && r.on("zero") -> -high * 10
            else -> t * 10 } }
    override fun won(i: Int): Boolean { val g = gains(); return if (mode == 2 || mode == 6) g[i] == g.max() else if (team(i) == team(bidder)) made(bidder) else !made(bidder) && g[i] == g.max() }

    // Görünüm

    override fun view(): Obj = linkedMapOf("phase" to phase.name, "dealer" to dealer, "bidder" to bidder, "high" to high, "trump" to trump, "opened" to opened, "size" to size, "trick" to trick.map { listOf(it.first, it.second) }, "last" to last.map { listOf(it.first, it.second) }, "best" to (best()?.first ?: -1), "gains" to if (over) gains() else null)
    override fun seat(i: Int): Obj = mapOf("cards" to hands[i].size, "took" to took[i], "sum" to sum(i), "bid" to bids[i], "team" to team(i))
    override fun mine(i: Int): Obj { val t = !over && i == cur; val ok = if (t && phase == Phase.PLAY) legal(i) else emptyList()
        return mapOf("hand" to hands[i], "ok" to ok, "my" to mapOf("turn" to t, "wait" to t, "do" to if (t) phase.name else "", "from" to if (phase == Phase.SAY) 1 else maxOf(least, high + 1), "to" to size)) }

    // Bilgisayar

    /** Bu koz ile kaç el alınır? */
    private fun worth(h: List<Int>, t: Int): Double {
        var x = 0.0; val by = (0..3).map { s -> h.filter { suit(it) == s }.map(::rank).sortedDescending() }; val k = by[t]; val f = 52.0 / (4 * size)
        for (q in k) x += when (q) { 14 -> 1.0; 13 -> if (k.size > 1) .92 else .5; 12 -> if (k.size > 2) .75 else .3; 11 -> if (k.size > 3) .6 else .2; else -> 0.0 }
        x += maxOf(0, k.size - 3) * .85
        for (s in 0..3) if (s != t) { val l = by[s]; for (q in l) x += when (q) { 14 -> if (l.size > 6) .6 else .92; 13 -> if (l.size in 2..5) .65 else .25; 12 -> if (l.size in 3..4) .3 else .05; else -> 0.0 }; if (k.size >= 3) x += when (l.size) { 0 -> 1.1; 1 -> .6; else -> 0.0 } * minOf(1.0, (k.size - 2) / 2.0) }
        return x * (if (n == 3) 1.12 else 1.0) * f.coerceAtMost(1.0)
    }
    private fun pickTrump(i: Int) = (0..3).maxByOrNull { worth(hands[i], it) + hands[i].count { c -> suit(c) == it } * .01 }!!

    override fun move(i: Int, level: Int): Obj {
        val h = hands[i]; val slip = if (level == 0) rnd.nextDouble() < .3 else false
        return when (phase) {
            Phase.SAY -> mapOf("t" to "bid", "n" to (worth(h, 0) + (if (level == 0) rnd.nextDouble(-1.0, 1.5) else .6)).toInt().coerceIn(1, size))
            Phase.BID -> { val v = worth(h, pickTrump(i)) + (if (kitty) 1.6 else .4) + (if (teams) 2.6 else 0.0) + (if (level == 0) rnd.nextDouble(-1.5, .6) else rnd.nextDouble(-.3, .3)); val lo = maxOf(least, high + 1)
                // Ortağın önündeyken üstüne çıkmaya gerek yok
                val mate = teams && bidder >= 0 && bidder != i && team(bidder) == team(i)
                mapOf("t" to "bid", "n" to if (lo <= size && v >= lo + (if (mate) 1.5 else 0.0)) lo else 0) }
            Phase.BURY -> { val t = pickTrump(i); val c = h.filter { suit(it) != t }.sortedBy { x -> val l = h.count { suit(it) == suit(x) }; rank(x) + l * 2.2 + (if (rank(x) == 14) 30 else if (rank(x) == 13 && l > 1) 14 else 0) }; mapOf("t" to "bury", "l" to (c + h.filter { suit(it) == t }.sortedBy(::rank)).take(4)) }
            Phase.KOZ -> mapOf("t" to "trump", "s" to pickTrump(i))
            Phase.PLAY -> mapOf("t" to "play", "c" to (legal(i).let { l -> if (slip) l.random(rnd) else choose(i, l, level) }))
        }
    }

    /** Bu kartı elinde geçebilecek görülmemiş kart kaldı mı? */
    private fun master(i: Int, c: Int) = (rank(c) + 1..14).all { val x = card(suit(c), it); x in seen || x in hands[i] }
    private fun choose(i: Int, l: List<Int>, level: Int): Int {
        if (l.size == 1) return l[0]
        val h = hands[i]; val low = compareBy<Int>({ if (suit(it) == trump) 1 else 0 }, { rank(it) }, { h.count { c -> suit(c) == suit(it) } })
        val others = (0 until n).filter { it != i && team(it) != team(i) }
        if (trick.isEmpty()) {
            val left = (2..14).count { val c = card(trump.coerceAtLeast(0), it); c !in seen && c !in h }
            val side = l.filter { suit(it) != trump }
            // Kesilme tehlikesi yoksa en büyükler, koz topluyorsa koz
            val safe = side.filter { c -> master(i, c) && (left == 0 || others.none { out[it][suit(c)] } || level < 2 && rnd.nextBoolean()) && (left == 0 || (2..14).count { val x = card(suit(c), it); x !in seen && x !in h } >= others.size) }
            safe.minByOrNull { h.count { c -> suit(c) == suit(it) } }?.let { return it }
            val t = l.filter { suit(it) == trump }
            if (left > 0 && t.isNotEmpty() && team(i) == team(bidder)) t.filter { master(i, it) }.maxByOrNull(::rank)?.let { return it }
            // Yan rengi tüketip kozla kesmeye çalış
            if (side.isNotEmpty()) return side.minWithOrNull(compareBy({ if (rank(it) == 13 && h.any { c -> suit(c) == suit(it) && rank(c) < 13 }) 30 else if (rank(it) >= 12) 12 else 0 }, { h.count { c -> suit(c) == suit(it) } }, { rank(it) }))!!
            return if (left == 0) l.maxByOrNull(::rank)!! else l.minByOrNull(::rank)!!
        }
        val top = best()!!; val mine = teams && team(top.first) == team(i); val lastOne = trick.size == n - 1
        val win = l.filter { beats(it, top.second) }
        if (mine && (lastOne || suit(top.second) == trump || master(i, top.second)) || win.isEmpty()) return l.minWithOrNull(low)!!
        if (lastOne) return win.minWithOrNull(low)!!
        // Arkadan gelen var: ya kesin alan kart ya da zorunlu en küçük
        val sure = win.filter { master(i, it) }
        if (sure.isNotEmpty()) return sure.minWithOrNull(low)!!
        val lose = l.filter { it !in win }
        return if (suit(win[0]) == trump) win.minByOrNull(::rank)!! else if (lose.isNotEmpty()) lose.minWithOrNull(low)!! else win.maxByOrNull(::rank)!!
    }

    override fun tip(i: Int): Obj? {
        if (over || i != cur) return null; val m = move(i, 2)
        return when (phase) {
            Phase.SAY -> mapOf("n" to m.i("n"), "x" to "Elin yaklaşık ${m.i("n")} el alır")
            Phase.BID -> { val v = (worth(hands[i], pickTrump(i)) + (if (kitty) 1.6 else 0.0) + (if (teams) 2.6 else 0.0)).toInt(); mapOf("n" to m.i("n"), "x" to if (m.i("n") > 0) "${m.i("n")} söyleyebilirsin, kozun ${SUITS[pickTrump(i)]} olur" else if (teams) "Ortağınla yaklaşık $v el alırsınız, pas de" else "Elin yaklaşık $v el alır, pas de") }
            Phase.BURY -> mapOf("l" to m.ints("l"), "x" to "Bu dört kartı göm")
            Phase.KOZ -> mapOf("s" to m.i("s"), "x" to "Kozun ${SUITS[m.i("s")]} olsun")
            Phase.PLAY -> { val c = m.i("c"); val b = best(); mapOf("c" to c, "x" to when { legal(i).size == 1 -> "Atabileceğin tek kart bu"; b == null -> if (master(i, c)) "Bunu geçecek kart kalmadı" else "Buradan aç, büyüklerin dursun"; beats(c, b.second) -> if (master(i, c)) "Bu eli alırsın" else "Bununla eli zorlarsın"; teams && team(b.first) == team(i) -> "Eli ortağın alıyor, küçüğünü at"; else -> "Bu eli alamazsın, küçüğünü ver" }) }
        }
    }
}
