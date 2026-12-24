package com.virtus.tombala.poly

import kotlin.random.Random

/** Rastgele ama kurala uygun oyuncular: oyunun hiç takılmadığını ve hesabın tutmadığı bir an olmadığını sınar. */
object PolyFuzz {
    fun check(g: Engine) {
        for (q in g.players) { check(q.cash >= 0) { "eksi para ${q.name}" }; check(q.pos in 0..39); if (q.out) check(g.props(q.id).isEmpty() && q.cash == 0) }
        for (i in 0 until 40) { check(g.owner[i] == -1 || Board.squares[i].ownable); check(g.level[i] in 0..5); if (g.level[i] > 0) check(!g.mort[i] && g.owner[i] >= 0)
            if (g.level[i] > 0) check(Board.groupOf(i).all { g.owner[it] == g.owner[i] }) { "grup bozuk" } }
        if (g.rules.on("limited")) check(g.housesLeft() >= 0 && g.hotelsLeft() >= 0) { "ev sayısı" }
        val held = g.players.sumOf { it.free.size }; check(held <= 2)
        if (!g.over) check(g.players.count { !it.out } > 1)
    }

    /** Oyunu en çok [max] adım oynatır, adım sayısını verir. */
    fun play(seed: Int, rules: Rules, n: Int, max: Int = 5000, reload: Boolean = true): Pair<Engine, Int> {
        val r = Random(seed); var g = Engine(rules, List(n) { Pl(it + 1, "O${it + 1}", it, it) }, Random(seed + 1)); g.begin()
        var k = 0
        while (!g.over && k < max) {
            k++
            if (reload && k % 97 == 0) { val a = Json.write(g.save()); g = Engine.load(Json.obj(a)); val b = Json.write(g.save()); check(a == b) { "kayıt aynı dönmedi" } }
            val live = g.players.filter { !it.out }
            // Arada herkes kendi işini yapar
            val x = live.random(r); val mine = g.props(x.id)
            when (r.nextInt(12)) {
                0, 1 -> if (mine.isNotEmpty()) g.act(x.id, mapOf("a" to "build", "p" to mine.random(r)))
                2 -> if (mine.isNotEmpty() && r.nextInt(6) == 0) g.act(x.id, mapOf("a" to listOf("mort", "sell").random(r), "p" to mine.random(r)))
                3 -> if (mine.isNotEmpty()) g.act(x.id, mapOf("a" to "unmort", "p" to mine.random(r)))
                4 -> { val t = live.random(r); val th = g.props(t.id); if (t !== x) g.act(x.id, mapOf("a" to "offer", "to" to t.id, "gc" to g.mk.amt(r.nextInt(0, 200)), "gp" to mine.shuffled(r).take(r.nextInt(2)), "wp" to th.shuffled(r).take(r.nextInt(3)), "wc" to if (r.nextInt(3) == 0) r.nextInt(100) else 0, "wj" to r.nextInt(2) * r.nextInt(2))) }
                5 -> g.offers.randomOrNull(r)?.let { o -> g.act(o.to, mapOf("a" to listOf("accept", "accept", "reject").random(r), "id" to o.id)) }
            }
            check(g)
            if (g.over) break
            val au = g.auction; val w = g.waiting()
            if (w == null && au != null) {
                val q = g.players.filter { !it.out }.random(r); val lim = g.mk.squares[au.prop].price * (0.6 + r.nextDouble() * 0.6)
                val e = if (au.high + g.mk.amt(10) < lim && q.cash > au.high + g.mk.amt(10)) g.act(q.id, mapOf("a" to "bid", "v" to au.high + r.nextInt(1, 40) * g.mk.amt(4) / 4 + 1)) else g.act(q.id, mapOf("a" to "pass"))
                if (r.nextInt(60) == 0) g.closeAuction()
            } else if (w != null) {
                val q = g.p(w); val d = g.debts.firstOrNull()
                if (d != null) { if (r.nextInt(3) == 0) g.auto(w) else { val p = g.props(w); val e = if (p.isEmpty()) g.act(w, mapOf("a" to "broke")) else g.act(w, mapOf("a" to listOf("mort", "sell").random(r), "p" to p.random(r))); if (r.nextInt(20) == 0) g.auto(w) } }
                else {
                    val a = when (g.phase) { Engine.Phase.ROLL -> if (q.jail > 0 && r.nextInt(3) == 0) listOf("payjail", "cardjail").random(r) else "roll"; Engine.Phase.BUY -> if (q.cash > g.mk.squares[q.pos].price + 50) "buy" else "decline"; Engine.Phase.CARD -> "ok"; Engine.Phase.END -> "end"; else -> error("bekleme takıldı") }
                    val s = g.step; val e = g.act(w, mapOf("a" to a, "step" to s))
                    if (e != null && a != "payjail" && a != "cardjail") error("$a: $e")
                    // Aynı basışın ikincisi hiçbir şey yapmamalı
                    if (e == null && !g.over && r.nextInt(40) == 0) { val b = Json.write(g.save()); g.act(w, mapOf("a" to a, "step" to s)); check(b == Json.write(g.save())) { "çift basış" } }
                }
            } else error("kimse beklenmiyor")
            check(g)
        }
        return g to k
    }
}
